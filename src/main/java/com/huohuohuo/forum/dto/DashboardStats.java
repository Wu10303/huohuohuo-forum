package com.huohuohuo.forum.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class DashboardStats {
    private Integer totalUsers;
    private Integer totalPosts;
    private Integer totalComments;
    private Integer todayNewUsers;
    private Integer todayNewPosts;
    private Integer activeUsers;
}
