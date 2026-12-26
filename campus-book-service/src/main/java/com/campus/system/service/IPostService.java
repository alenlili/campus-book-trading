package com.campus.system.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.IService;
import com.campus.system.entity.Post;

public interface IPostService extends IService<Post> {

    void publishPost(Post post, Long currentUserId);

    void deletePost(Long postId, Long currentUserId);

    // feedType: 0-广场/社区正常流, 1-我的关注流
    Page<Post> getPostPage(Long communityId, Integer page, Integer size, Long currentUserId, Integer feedType);

    Post getPostDetail(Long id, Long currentUserId);
    Page<Post> getPrivateSpaceFeed(Long currentUserId, Integer page, Integer size);

}
