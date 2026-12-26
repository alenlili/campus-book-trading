package com.campus.system.service.seller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.system.entity.Post;

import java.util.List;
import java.util.Map;

/**
 * 商家经营后台互动管理服务接口
 */
public interface ISellerInteractService {

    Map<String, Object> getMyBookComments(Integer pageNum, Integer pageSize, Long currentSellerId);

    List<Map<String, Object>> getCommentThread(Long id, Long currentSellerId);

    Page<Post> getMyPosts(Integer pageNum, Integer pageSize, Long currentSellerId);

    // 首次发布动态时一并开通商家空间。
    void quickPublishPost(Post post, Long currentSellerId);

    void deleteMyPost(Long id, Long currentSellerId);

    // 商家可删除自己的留言，也可管理本店商品和动态下的留言。
    void deleteMyComment(Long id, Long currentSellerId);
}
