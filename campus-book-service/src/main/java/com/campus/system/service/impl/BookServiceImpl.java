package com.campus.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.campus.system.service.cache.BookFeedCache;
import com.campus.system.service.cache.BookFeedCache.Ranking;
import com.campus.system.dto.BookPage;
import com.campus.system.dto.BookSearch;
import com.campus.system.entity.Book;
import com.campus.system.entity.User;
import com.campus.system.entity.UserAddress;
import com.campus.system.mapper.BookMapper;
import com.campus.system.service.IBookService;
import com.campus.system.service.IUserAddressService;
import com.campus.system.service.IUserService;
import com.campus.common.utils.FileGCEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.RequestEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.io.File;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

@Service
public class BookServiceImpl extends ServiceImpl<BookMapper, Book> implements IBookService {
    private static final Logger log = LoggerFactory.getLogger(BookServiceImpl.class);
    private static final Path BASE_UPLOAD_PATH = Paths.get(System.getProperty("user.dir") + File.separator + "upload")
            .toAbsolutePath()
            .normalize();
    private static final long MAX_COVER_IMAGE_BYTES = 5L * 1024L * 1024L;

    @Autowired
    private IUserService userService;

    @Autowired
    private BookFeedCache feedCache;

    @Autowired
    private IUserAddressService userAddressService;

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private FileGCEngine fileGCEngine;

    private void attachCampus(Book book, User seller) {
        if (seller != null && Integer.valueOf(2).equals(seller.getStudentAuthStatus())) {
            book.setSellerSchool(seller.getSchool());
            book.setSellerCampus(seller.getCampus());
        }
    }

    private boolean isMerchant(User user) {
        return user != null && user.getUserType() != null && user.getUserType() == 1;
    }

    @Override
    public void publishBook(Book book, Long userId) {
        // 校验发布必填项
        if (book.getTitle() == null || book.getPrice() == null) {
            throw new IllegalArgumentException("书名和价格为必填项");
        }

        // 分类不能为空，缺省时使用默认分类
        if (book.getCategoryId() == null) {
            book.setCategoryId(1);
        }

        book.setId(null);
        book.setIsDeleted(0);
        book.setViewCount(0);
        book.setWantCount(0);
        book.setCreateTime(LocalDateTime.now());
        book.setUpdateTime(book.getCreateTime());
        book.setUserId(userId);

        // 卖家类型以数据库中的账号身份为准
        User user = userService.getById(userId);

        if (user != null && user.getStatus() != null && user.getStatus() == 1) {
            throw new SecurityException("您的账号处于违规封禁状态，无法发布商品");
        }

        if (isMerchant(user)) {
            // 认证商家发布的图书标记为官方商品
            book.setSellerType("official");
            // 商家可设置多件库存，默认一件
            if (book.getStock() == null) {
                book.setStock(1);
            }
        } else {
            // 普通用户按个人闲置处理
            book.setSellerType("c2c");
            // 个人闲置商品库存固定为一件
            book.setStock(1);
        }

        validateListing(book, userId, isMerchant(user));
        if (Byte.valueOf((byte) 1).equals(book.getIsElectronic())) book.setStock(99999);
        book.setStatus(book.getStock() == 0 ? BookInventory.SOLD_OUT : BookInventory.ON_SALE);
        normalizeRemoteCoverImage(book);

        boolean saved = this.save(book);
        if (!saved) {
            throw new RuntimeException("数据库写入失败");
        }
    }

    @Override
    public BookPage search(BookSearch query, Long viewer) {
        query.validate();
        Map<Integer, Integer> weights = new HashMap<>();
        if ("recommend".equals(query.getSort())) {
            if (viewer == null) {
                query.setSort("hot");
            } else {
                // 购买比收藏更能反映阅读偏好。没有行为记录时，按热度和上架时间补足。
                baseMapper.favoriteCategories(viewer).forEach(id -> weights.merge(id, 1, Integer::sum));
                baseMapper.paidCategories(viewer).forEach(id -> weights.merge(id, 3, Integer::sum));
            }
        }

        boolean shared = query.isSharedPage() && (viewer == null || !baseMapper.hasBlocks(viewer));
        Ranking page = shared
                ? feedCache.firstPage(query.getSort(), () -> rank(query, null, Map.of()))
                : rank(query, viewer, weights);
        List<Book> cards = readCards(page, viewer);
        if (shared && cards.size() != page.ids().size()) {
            // 失效消息和交易提交可能交错，按当前用户的可见范围补齐本页。
            feedCache.invalidate();
            page = rank(query, viewer, weights);
            cards = readCards(page, viewer);
        }
        return new BookPage(cards, page.total(), !weights.isEmpty());
    }

    private Ranking rank(BookSearch query, Long viewer, Map<Integer, Integer> weights) {
        long total = baseMapper.countBooks(query, viewer);
        List<Long> ids = total > query.getOffset() ? baseMapper.rankBooks(query, viewer, weights) : List.of();
        return new Ranking(ids, total);
    }

    private List<Book> readCards(Ranking page, Long viewer) {
        return page.ids().isEmpty() ? List.of() : baseMapper.readCards(page.ids(), viewer);
    }

    @Override
    public List<Map<String, String>> listCampuses(Long viewer) {
        return baseMapper.listCampuses(viewer);
    }

    @Override
    public Book getBookDetail(Long id) {
        // 详情允许查询已逻辑删除的记录，便于展示失效状态
        Book book = this.getById(id);

        if (book == null) {
            throw new IllegalArgumentException("商品走丢了~");
        }

        // 仅对未删除商品累计浏览量，保留原更新时间
        if (book.getIsDeleted() != null && book.getIsDeleted() == 0) {
            int currentViews = book.getViewCount() == null ? 0 : book.getViewCount();
            book.setViewCount(currentViews + 1);
            this.update()
                    .setSql("view_count = IFNULL(view_count, 0) + 1, update_time = update_time")
                    .eq("id", book.getId())
                    .update();
        }

        // 查询卖家资料
        User seller = userService.getById(book.getUserId());
        if (seller != null) {
            book.setSellerNickname(seller.getNickname() != null ? seller.getNickname() : "神秘卖家");
            book.setSellerAvatar(seller.getAvatar());
            attachCampus(book, seller);
            book.setSellerBio(seller.getBio());

            // 补充卖家账号状态
            book.setSellerStatus(seller.getStatus());

            // 补充信用和粉丝数
            book.setFansCount(seller.getFansCount() != null ? seller.getFansCount() : 0);
            book.setReviewCount(seller.getReviewCount() != null ? seller.getReviewCount() : 0);
            book.setSellerRating(seller.getSellerRating() != null ? seller.getSellerRating() : java.math.BigDecimal.ZERO);
            book.setBuyerRating(seller.getBuyerRating() != null ? seller.getBuyerRating() : java.math.BigDecimal.ZERO);
        }

        // 查询卖家默认发货地
        QueryWrapper<UserAddress> addressQw = new QueryWrapper<>();
        addressQw.eq("user_id", book.getUserId())
                .orderByDesc("is_default", "create_time")
                .last("limit 1");
        UserAddress address = userAddressService.getOne(addressQw);

        if (address != null && address.getCity() != null) {
            book.setSellerCity(address.getCity());
        }
        return book;
    }

    @Override
    public List<Book> getUserBooks(Long userId) {
        QueryWrapper<Book> qw = new QueryWrapper<>();
        qw.eq("user_id", userId).eq("is_deleted", 0).orderByDesc("create_time");
        List<Book> books = this.list(qw);
        if (!books.isEmpty()) {
            User seller = userService.getById(userId);
            books.forEach(book -> attachCampus(book, seller));
        }
        return books;
    }

    private Book lockOwnedBook(Long id, Long currentUserId) {
        Book book = baseMapper.lockById(id);
        if (book == null || currentUserId == null || !currentUserId.equals(book.getUserId())) {
            throw new SecurityException("无权操作该商品");
        }
        if (Integer.valueOf(1).equals(book.getIsDeleted())) {
            throw new SecurityException("该商品已被封锁或删除");
        }
        return book;
    }

    @Override
    @Transactional
    public void offlineBook(Long id, Long currentUserId) {
        lockOwnedBook(id, currentUserId);
        this.update().set("status", BookInventory.OFFLINE).eq("id", id).update();
    }

    @Override
    @Transactional
    public void onlineBook(Long id, Long currentUserId) {
        Book book = lockOwnedBook(id, currentUserId);
        if (book.getStock() == null || book.getStock() <= 0) {
            if ("official".equals(book.getSellerType())) {
                throw new IllegalArgumentException("请先补充库存");
            }
            // 个人闲置只有一件。订单取消或完成前，这件书仍被原订单占用。
            if (baseMapper.hasOpenOrder(id)) {
                throw new IllegalArgumentException("还有交易未完成，暂时无法上架");
            }
            book.setStock(1);
        }
        this.update().set("status", BookInventory.ON_SALE).set("stock", book.getStock()).eq("id", id).update();
    }

    @Override
    @Transactional
    public void updateBookInfo(Book book, Long currentUserId) {
        if (book.getId() == null) throw new IllegalArgumentException("商品ID不能为空");
        Book current = lockOwnedBook(book.getId(), currentUserId);
        User owner = userService.getById(currentUserId);
        if (owner == null || !Integer.valueOf(0).equals(owner.getStatus())) {
            throw new SecurityException("账号异常，暂时无法修改商品");
        }

        BookInventory.prepareEdit(current, book);
        // 书仓中可单独修改库存，未提交的书名、价格和电子资料沿用当前值。
        if (book.getTitle() == null) book.setTitle(current.getTitle());
        if (book.getPrice() == null) book.setPrice(current.getPrice());
        if (book.getFileUrl() == null) book.setFileUrl(current.getFileUrl());
        validateListing(book, currentUserId, isMerchant(owner));

        normalizeRemoteCoverImage(book);
        if (book.getCoverImage() != null && !book.getCoverImage().equals(current.getCoverImage())) {
            fileGCEngine.deletePhysicalFile(current.getCoverImage());
        }
        if (book.getDetailImages() != null) {
            fileGCEngine.compareAndDestroy(current.getDetailImages(), book.getDetailImages());
        }
        book.setUpdateTime(LocalDateTime.now());
        this.updateById(book);
    }

    @Override
    @Transactional
    public void softDeleteBook(Long id, Long currentUserId) {
        lockOwnedBook(id, currentUserId);
        this.update().set("status", BookInventory.OFFLINE).set("is_deleted", 1).eq("id", id).update();
    }

    @Override
    public Book getBookInfoByIsbn(String isbn) {
        if (isbn == null || isbn.trim().isEmpty()) {
            throw new IllegalArgumentException("ISBN码不能为空");
        }

        String cleanIsbn = isbn.trim().replace("-", "").replace(" ", "");
        if (!cleanIsbn.matches("[0-9]{9}[0-9Xx]|[0-9]{13}")) {
            throw new IllegalArgumentException("请输入 10 位或 13 位 ISBN");
        }
        String apiUrl = "https://openlibrary.org/api/books?bibkeys=ISBN:"
                + URLEncoder.encode(cleanIsbn, StandardCharsets.UTF_8)
                + "&jscmd=data&format=json";

        RequestEntity<Void> request = RequestEntity.get(URI.create(apiUrl))
                .header(HttpHeaders.USER_AGENT, "CampusBookTrading/1.0")
                .build();
        Map<String, Object> body;
        try {
            body = restTemplate.exchange(request, Map.class).getBody();
        } catch (org.springframework.web.client.RestClientException e) {
            Book history = getBookInfoFromLocalHistory(cleanIsbn);
            if (history != null) return history;
            throw new IllegalStateException("书目信息暂时不可用，请手动填写");
        }

        if (body == null || body.isEmpty()) {
            Book localBook = getBookInfoFromLocalHistory(cleanIsbn);
            if (localBook != null) {
                return localBook;
            }
            throw new IllegalStateException("Open Library 未收录该ISBN对应的书籍信息，请手动填写");
        }

        Object rawData = body.get("ISBN:" + cleanIsbn);
        if (!(rawData instanceof Map<?, ?> data)) {
            Book localBook = getBookInfoFromLocalHistory(cleanIsbn);
            if (localBook != null) {
                return localBook;
            }
            throw new IllegalStateException("Open Library 未收录该ISBN对应的书籍信息，请手动填写");
        }

        Book book = new Book();
        book.setIsbn(cleanIsbn);

        Object title = data.get("title");
        if (title != null) {
            book.setTitle(title.toString());
        }

        String author = getOpenLibraryAuthors(data.get("authors"));
        if (!author.isEmpty()) {
            book.setAuthor(author);
        }

        String coverImage = getOpenLibraryCoverImage(data.get("cover"));
        if (!coverImage.isEmpty()) {
            book.setCoverImage(toCoverProxyPath(coverImage));
        }

        Object notes = data.get("notes");
        if (notes != null) {
            book.setDescription(notes.toString());
        }

        fillBookInfoFromLocalHistory(book, cleanIsbn);

        return book;
    }

    private Book getBookInfoFromLocalHistory(String cleanIsbn) {
        Book historyBook = findLocalHistoryBook(cleanIsbn);
        if (historyBook == null) {
            return null;
        }

        Book book = new Book();
        book.setIsbn(cleanIsbn);
        book.setTitle(historyBook.getTitle());
        book.setAuthor(historyBook.getAuthor());
        book.setOriginalPrice(historyBook.getOriginalPrice());

        String coverImage = historyBook.getCoverImage();
        if (coverImage != null && !coverImage.trim().isEmpty()) {
            if (coverImage.startsWith("http://") || coverImage.startsWith("https://")) {
                book.setCoverImage(toCoverProxyPath(coverImage));
            } else {
                book.setCoverImage(coverImage);
            }
        }

        return book;
    }

    private void fillBookInfoFromLocalHistory(Book book, String cleanIsbn) {
        Book localBook = findLocalHistoryBook(cleanIsbn);
        if (localBook == null) {
            return;
        }

        if (book.getOriginalPrice() == null && localBook.getOriginalPrice() != null) {
            book.setOriginalPrice(localBook.getOriginalPrice());
        }
        if (localBook.getCoverImage() != null && !localBook.getCoverImage().trim().isEmpty()) {
            String localCoverImage = localBook.getCoverImage().trim();
            if (localCoverImage.startsWith("http://") || localCoverImage.startsWith("https://")) {
                book.setCoverImage(toCoverProxyPath(localCoverImage));
            } else {
                book.setCoverImage(localCoverImage);
            }
        }
    }

    private Book findLocalHistoryBook(String cleanIsbn) {
        return this.getOne(new QueryWrapper<Book>()
                .select("title", "author", "original_price", "cover_image")
                .eq("isbn", cleanIsbn)
                .and(w -> w.isNotNull("title").or().isNotNull("author").or().isNotNull("original_price").or().isNotNull("cover_image"))
                .orderByDesc("update_time")
                .orderByDesc("create_time")
                .last("limit 1"), false);
    }

    private String getOpenLibraryAuthors(Object authorsValue) {
        if (!(authorsValue instanceof List<?> authors)) {
            return "";
        }

        List<String> names = new ArrayList<>();
        for (Object authorValue : authors) {
            if (authorValue instanceof Map<?, ?> author && author.get("name") != null) {
                names.add(author.get("name").toString());
            }
        }
        return String.join("、", names);
    }

    private String getOpenLibraryCoverImage(Object coverValue) {
        if (!(coverValue instanceof Map<?, ?> cover)) {
            return "";
        }

        Object image = cover.get("large");
        if (image == null) {
            image = cover.get("medium");
        }
        if (image == null) {
            image = cover.get("small");
        }
        return image == null ? "" : image.toString();
    }

    private void normalizeRemoteCoverImage(Book book) {
        if (book == null || book.getCoverImage() == null) {
            return;
        }

        String coverImage = book.getCoverImage().trim();
        String remoteCoverUrl = extractRemoteCoverUrl(coverImage);
        if (remoteCoverUrl == null || remoteCoverUrl.isEmpty()) {
            return;
        }

        String localCoverImage = cacheRemoteCoverImage(remoteCoverUrl, book.getIsbn());
        if (!localCoverImage.isEmpty()) {
            book.setCoverImage(localCoverImage);
        }
    }

    private String toCoverProxyPath(String coverImageUrl) {
        if (coverImageUrl == null || coverImageUrl.trim().isEmpty()) {
            return "";
        }
        return "/system/book/cover?url=" + URLEncoder.encode(coverImageUrl.trim(), StandardCharsets.UTF_8);
    }

    @Override
    public String cacheRemoteCoverImage(String coverImageUrl, String isbn) {
        if (coverImageUrl == null || coverImageUrl.trim().isEmpty()) {
            return "";
        }

        try {
            URI uri = URI.create(coverImageUrl.trim());
            if (!isAllowedOpenLibraryCover(uri)) {
                return "";
            }

            String extension = getCoverImageExtension(uri.getPath());
            Path targetDir = BASE_UPLOAD_PATH.resolve("book").normalize();
            if (!targetDir.startsWith(BASE_UPLOAD_PATH)) {
                return "";
            }
            Files.createDirectories(targetDir);

            String storageKey = buildCoverStorageKey(coverImageUrl, isbn);
            Path targetFile = targetDir.resolve("openlibrary-" + storageKey + extension).normalize();
            if (!targetFile.startsWith(targetDir)) {
                return "";
            }
            if (Files.exists(targetFile) && Files.isRegularFile(targetFile)) {
                return "/upload/book/" + targetFile.getFileName();
            }

            RequestEntity<Void> request = RequestEntity.get(uri)
                    .header(HttpHeaders.USER_AGENT, "CampusBookTrading/1.0")
                    .build();
            ResponseEntity<byte[]> imageResponse = restTemplate.exchange(request, byte[].class);
            byte[] imageBytes = imageResponse.getBody();
            MediaType contentType = imageResponse.getHeaders().getContentType();
            if (!imageResponse.getStatusCode().is2xxSuccessful()
                    || imageBytes == null
                    || imageBytes.length == 0
                    || imageBytes.length > MAX_COVER_IMAGE_BYTES
                    || contentType == null
                    || !"image".equalsIgnoreCase(contentType.getType())) {
                return "";
            }

            Files.write(targetFile, imageBytes);
            return "/upload/book/" + targetFile.getFileName();
        } catch (Exception e) {
            log.warn("Open Library 封面缓存失败，url={}", coverImageUrl, e);
            return "";
        }
    }

    private String extractRemoteCoverUrl(String coverImage) {
        if (coverImage == null || coverImage.trim().isEmpty()) {
            return null;
        }

        String value = coverImage.trim();
        try {
            if (value.startsWith("/system/book/cover")) {
                return getQueryParam(URI.create("http://localhost" + value), "url");
            }

            if (value.startsWith("http://") || value.startsWith("https://")) {
                URI uri = URI.create(value);
                if ("/system/book/cover".equals(uri.getPath())) {
                    return getQueryParam(uri, "url");
                }
                if (isAllowedOpenLibraryCover(uri)) {
                    return value;
                }
            }
        } catch (Exception ignored) {
            return null;
        }
        return null;
    }

    private String getQueryParam(URI uri, String paramName) {
        String rawQuery = uri.getRawQuery();
        if (rawQuery == null || rawQuery.isEmpty()) {
            return null;
        }

        for (String pair : rawQuery.split("&")) {
            int equalsIndex = pair.indexOf('=');
            if (equalsIndex <= 0) {
                continue;
            }

            String key = URLDecoder.decode(pair.substring(0, equalsIndex), StandardCharsets.UTF_8);
            if (paramName.equals(key)) {
                return URLDecoder.decode(pair.substring(equalsIndex + 1), StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    public static boolean isAllowedOpenLibraryCover(URI uri) {
        return "https".equalsIgnoreCase(uri.getScheme())
                && "covers.openlibrary.org".equalsIgnoreCase(uri.getHost())
                && uri.getRawUserInfo() == null && (uri.getPort() == -1 || uri.getPort() == 443)
                && uri.getRawPath().matches("/b/(id|isbn|olid|oclc|lccn)/[A-Za-z0-9-]+[.](jpg|jpeg|png|webp)");
    }

    private String buildCoverStorageKey(String coverImageUrl, String isbn) throws Exception {
        String safeIsbn = isbn == null ? "" : isbn.replaceAll("[^0-9Xx]", "");
        byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(coverImageUrl.getBytes(StandardCharsets.UTF_8));
        String urlHash = HexFormat.of().formatHex(digest).substring(0, 16);
        return safeIsbn.isEmpty() ? urlHash : safeIsbn + "-" + urlHash;
    }

    private String getCoverImageExtension(String path) {
        if (path == null) {
            return ".jpg";
        }

        String lowerPath = path.toLowerCase();
        if (lowerPath.endsWith(".png")) {
            return ".png";
        }
        if (lowerPath.endsWith(".webp")) {
            return ".webp";
        }
        if (lowerPath.endsWith(".jpeg")) {
            return ".jpeg";
        }
        return ".jpg";
    }

    private void validateListing(Book book, Long owner, boolean merchant) {
        if (book.getTitle() == null || book.getTitle().isBlank() || book.getPrice() == null
                || book.getPrice().signum() <= 0 || book.getPrice().scale() > 2) {
            throw new IllegalArgumentException("请填写书名和有效价格，金额最多两位小数");
        }
        if (book.getStock() != null && (book.getStock() < 0 || book.getStock() > 99999)) {
            throw new IllegalArgumentException("库存超出范围");
        }
        if (!merchant && book.getStock() != null && book.getStock() > 1) {
            throw new IllegalArgumentException("闲置商品仅可设置单件库存");
        }
        if (book.getFreightFee() != null && (book.getFreightFee().signum() < 0 || book.getFreightFee().scale() > 2)) {
            throw new IllegalArgumentException("请检查运费金额");
        }
        if (book.getIsElectronic() != null && book.getIsElectronic() != 0) {
            if (book.getIsElectronic() != 1 || !merchant) throw new SecurityException("仅认证商家可发布电子书");
            String url = book.getFileUrl();
            if (url == null || url.isBlank()) throw new IllegalArgumentException("请提供电子资料");
            if (url.startsWith("/") && !url.matches("/upload/ebook/" + owner + "-[a-f0-9]{32}\\.[a-z0-9]+")) {
                throw new IllegalArgumentException("请选择自己上传的资料");
            }
        }
    }
}
