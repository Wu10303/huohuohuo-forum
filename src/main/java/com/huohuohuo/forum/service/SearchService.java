package com.huohuohuo.forum.service;

import com.huohuohuo.forum.entity.Post;
import com.huohuohuo.forum.entity.User;
import com.huohuohuo.forum.mapper.PostMapper;
import com.huohuohuo.forum.mapper.UserMapper;
import com.huohuohuo.forum.util.PageUtil;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SearchService {

    private final PostMapper postMapper;
    private final UserMapper userMapper;
    private final ForumService forumService;

    public Map<String, Object> search(String keyword, String type, int page, int size) {
        Map<String, Object> result = new HashMap<>();

        if (StringUtils.isBlank(keyword)) {
            return result;
        }

        String searchKeyword = "%" + keyword + "%";
        int offset = PageUtil.offset(page, size);
        int limit = PageUtil.limit(size);

        if ("all".equals(type) || StringUtils.isBlank(type)) {
            // 搜索全部
            List<Post> posts = postMapper.searchByKeyword(searchKeyword, offset, limit);
            forumService.fillMissingPostAuthors(posts);
            List<User> users = userMapper.searchByKeyword(searchKeyword);
            result.put("posts", posts);
            result.put("users", users);
        } else if ("post".equals(type)) {
            // 只搜索帖子
            List<Post> posts = postMapper.searchByKeyword(searchKeyword, offset, limit);
            forumService.fillMissingPostAuthors(posts);
            result.put("posts", posts);
        } else if ("user".equals(type)) {
            // 只搜索用户
            List<User> users = userMapper.searchByKeyword(searchKeyword);
            result.put("users", users);
        }

        return result;
    }

    public List<Post> searchPosts(String keyword, int page, int size) {
        String searchKeyword = "%" + keyword + "%";
        List<Post> list = postMapper.searchByKeyword(searchKeyword, PageUtil.offset(page, size), PageUtil.limit(size));
        forumService.fillMissingPostAuthors(list);
        return list;
    }

    public List<User> searchUsers(String keyword) {
        String searchKeyword = "%" + keyword + "%";
        return userMapper.searchByKeyword(searchKeyword);
    }
}
