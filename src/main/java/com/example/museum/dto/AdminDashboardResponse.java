package com.example.museum.dto;

import com.example.museum.model.NewsPost;
import com.example.museum.model.Product;
import com.example.museum.model.Report;

import java.util.List;

public class AdminDashboardResponse {
    private Long userCount;
    private Long knowledgeItemCount;
    private Long newsPostCount;
    private Long productCount;
    private Long orderCount;
    private Long reportCount;
    private Long graphNodeCount;
    private Long graphEdgeCount;
    private List<NewsPost> recentPosts;
    private List<Product> lowStockProducts;
    private List<Report> recentReports;
    private List<AdminMonthlyTrendPoint> monthlyTrend;

    public Long getUserCount() {
        return userCount;
    }

    public void setUserCount(Long userCount) {
        this.userCount = userCount;
    }

    public Long getKnowledgeItemCount() {
        return knowledgeItemCount;
    }

    public void setKnowledgeItemCount(Long knowledgeItemCount) {
        this.knowledgeItemCount = knowledgeItemCount;
    }

    public Long getNewsPostCount() {
        return newsPostCount;
    }

    public void setNewsPostCount(Long newsPostCount) {
        this.newsPostCount = newsPostCount;
    }

    public Long getProductCount() {
        return productCount;
    }

    public void setProductCount(Long productCount) {
        this.productCount = productCount;
    }

    public Long getOrderCount() {
        return orderCount;
    }

    public void setOrderCount(Long orderCount) {
        this.orderCount = orderCount;
    }

    public Long getReportCount() {
        return reportCount;
    }

    public void setReportCount(Long reportCount) {
        this.reportCount = reportCount;
    }

    public Long getGraphNodeCount() {
        return graphNodeCount;
    }

    public void setGraphNodeCount(Long graphNodeCount) {
        this.graphNodeCount = graphNodeCount;
    }

    public Long getGraphEdgeCount() {
        return graphEdgeCount;
    }

    public void setGraphEdgeCount(Long graphEdgeCount) {
        this.graphEdgeCount = graphEdgeCount;
    }

    public List<NewsPost> getRecentPosts() {
        return recentPosts;
    }

    public void setRecentPosts(List<NewsPost> recentPosts) {
        this.recentPosts = recentPosts;
    }

    public List<Product> getLowStockProducts() {
        return lowStockProducts;
    }

    public void setLowStockProducts(List<Product> lowStockProducts) {
        this.lowStockProducts = lowStockProducts;
    }

    public List<Report> getRecentReports() {
        return recentReports;
    }

    public void setRecentReports(List<Report> recentReports) {
        this.recentReports = recentReports;
    }

    public List<AdminMonthlyTrendPoint> getMonthlyTrend() {
        return monthlyTrend;
    }

    public void setMonthlyTrend(List<AdminMonthlyTrendPoint> monthlyTrend) {
        this.monthlyTrend = monthlyTrend;
    }
}
