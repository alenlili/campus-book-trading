package com.campus.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.campus.system.entity.Book;
import com.campus.system.entity.Favorite;
import com.campus.system.entity.User;
import com.campus.system.mapper.FavoriteMapper;
import com.campus.system.service.IBookService;
import com.campus.system.service.IFavoriteService;
import com.campus.system.service.IUserAddressService;
import com.campus.system.service.IUserRelationService;
import com.campus.system.service.IUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import com.campus.system.entity.UserAddress;

@Service
public class FavoriteServiceImpl extends ServiceImpl<FavoriteMapper, Favorite> implements IFavoriteService {
    @Autowired
    private IBookService bookService;

    @Autowired
    private IUserAddressService addressService;

    @Autowired
    private IUserService userService;

    @Autowired
    private IUserRelationService relationService;

    @Override
    public List<Favorite> getFavoriteList(Long currentUserId) {
        QueryWrapper<Favorite> qw = new QueryWrapper<>();
        qw.eq("user_id", currentUserId).orderByDesc("create_time");
        List<Favorite> favorites = this.list(qw);

        if (favorites.isEmpty()) return favorites;
        // 书籍、卖家、默认发货地各查一次，避免收藏数量增加时逐条查库。
        Map<Long,Book> books = bookService.listByIds(favorites.stream().map(Favorite::getBookId).toList())
                .stream().collect(Collectors.toMap(Book::getId,b -> b));
        List<Long> sellerIds = books.values().stream().map(Book::getUserId).distinct().toList();
        Map<Long,User> sellers = sellerIds.isEmpty() ? Map.of() : userService.listByIds(sellerIds)
                .stream().collect(Collectors.toMap(User::getId,user -> user));
        Map<Long,UserAddress> addresses = sellerIds.isEmpty() ? Map.of() : addressService.list(
                new QueryWrapper<UserAddress>().in("user_id",sellerIds).eq("is_default",1))
                .stream().collect(Collectors.toMap(UserAddress::getUserId,address -> address,(first,ignored) -> first));

        // 一次查询双方的拉黑记录
        List<Long> blackListIds = relationService.getMutualBlacklistIds(currentUserId);

        // 收藏列表展示当前价格、库存和上架状态
        for (Favorite f : favorites) {
            Book book = books.get(f.getBookId());
            if (book != null) {
                f.setBookTitle(book.getTitle());
                f.setCoverImage(book.getCoverImage());
                f.setPrice(book.getPrice());
                f.setStatus(book.getStatus());
                f.setStock(book.getStock());

                f.setOriginalPrice(book.getOriginalPrice());
                f.setSellerType(book.getSellerType());
                f.setIsElectronic(Integer.valueOf(book.getIsElectronic()));
                f.setDeliverySupport(book.getDeliverySupport());
                f.setShippingType(book.getShippingType());
                f.setFreightFee(book.getFreightFee());

                Long sellerId = book.getUserId();

                // 查询卖家账号状态
                User seller = sellers.get(sellerId);
                f.setSellerStatus(seller != null ? seller.getStatus() : 1);

                // 任一方已拉黑时返回状态3，前端据此禁用交互
                if (blackListIds.contains(sellerId)) {
                    f.setRelationStatus(3);
                } else {
                    f.setRelationStatus(0);
                }

                // 查询卖家默认发货地
                UserAddress defaultAddr = addresses.get(sellerId);

                if (defaultAddr != null) {
                    f.setSellerProvince(defaultAddr.getProvince());
                    f.setSellerCity(defaultAddr.getCity());
                    f.setSellerDistrict(defaultAddr.getDistrict());
                } else {
                    f.setSellerCity("");
                    f.setSellerDistrict("");
                }

            } else {
                // 卖家已删除的商品标为失效
                f.setBookTitle("该商品已失效/被删除");
                f.setStatus((byte) 2);
                f.setStock(0);
                f.setSellerStatus(0);
                f.setRelationStatus(0);
            }
        }
        return favorites;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addFavorite(Favorite favorite, Long currentUserId) {
        favorite.setId(null);
        favorite.setUserId(currentUserId);
        Book book = bookService.getById(favorite.getBookId());
        if (book == null || book.getStatus() == null || book.getStatus() != 1
                || (book.getIsDeleted() != null && book.getIsDeleted() == 1)) {
            throw new IllegalArgumentException("商品不存在或已下架");
        }
        if (book.getUserId().equals(currentUserId)) {
            throw new IllegalArgumentException("不能收藏自己发布的商品");
        }

        // 防重检查
        long count = this.count(new QueryWrapper<Favorite>()
                .eq("user_id", currentUserId)
                .eq("book_id", favorite.getBookId()));
        if (count > 0) {
            throw new IllegalArgumentException("您已经把这本书加入收藏啦");
        }

        if (favorite.getFolderName() == null || favorite.getFolderName().isEmpty()) {
            favorite.setFolderName("默认收藏夹");
        }

        int quantity = favorite.getQuantity() == null ? 1 : favorite.getQuantity();
        OrderPricing.checkQuantity(book, quantity);
        favorite.setQuantity(quantity);
        favorite.setCreateTime(java.time.LocalDateTime.now());
        this.save(favorite);

        bookService.update()
                .setSql("want_count = IFNULL(want_count, 0) + 1")
                .eq("id", favorite.getBookId())
                .update();
    }

    @Override
    public void moveFolder(Favorite req, Long currentUserId) {
        Favorite favorite = this.getById(req.getId());

        if (favorite == null) {
            throw new IllegalArgumentException("收藏记录不存在");
        }
        // 仅可移动自己的收藏
        if (!favorite.getUserId().equals(currentUserId)) {
            throw new SecurityException("无权操作该记录");
        }

        favorite.setFolderName(req.getFolderName());
        this.updateById(favorite);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeFavorites(String ids, Long currentUserId) {
        List<String> idList = Arrays.asList(ids.split(","));

        // 删除前先查询对应书籍ID
        QueryWrapper<Favorite> query = new QueryWrapper<>();
        query.in("id", idList).eq("user_id", currentUserId);
        List<Favorite> favoritesToDelete = this.list(query.orderByAsc("id").last("FOR UPDATE"));

        if (favoritesToDelete.isEmpty()) {
            return;
        }

        // 删除本人选中的收藏
        this.removeByIds(favoritesToDelete.stream().map(Favorite::getId).toList());
        bookService.update()
                .setSql("want_count = GREATEST(IFNULL(want_count, 0) - 1, 0)")
                .in("id", favoritesToDelete.stream().map(Favorite::getBookId).toList())
                .update();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelByBookId(Long bookId, Long currentUserId) {
        QueryWrapper<Favorite> qw = new QueryWrapper<>();
        qw.eq("user_id", currentUserId).eq("book_id", bookId);
        boolean removed = this.remove(qw);

        // 同步 book 表的 want_count - 1
        if (removed) {
            bookService.update()
                    .setSql("want_count = GREATEST(IFNULL(want_count, 0) - 1, 0)")
                    .eq("id", bookId)
                    .update();
        }
    }

    @Override
    public boolean checkFavorite(Long bookId, Long currentUserId) {
        long count = this.count(new QueryWrapper<Favorite>()
                .eq("user_id", currentUserId)
                .eq("book_id", bookId));
        return count > 0;
    }
}
