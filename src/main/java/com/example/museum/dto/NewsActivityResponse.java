package com.example.museum.dto;

import com.example.museum.model.NewsComment;
import com.example.museum.model.NewsPost;

import java.util.ArrayList;
import java.util.List;

public class NewsActivityResponse {
    private int likedPostCount;
    private int favoritePostCount;
    private int commentCount;
    private int followedAuthorCount;
    private int publishedPostCount;
    private List<NewsPost> likedPosts = new ArrayList<>();
    private List<NewsPost> favoritePosts = new ArrayList<>();
    private List<NewsPost> publishedPosts = new ArrayList<>();
    private List<NewsComment> comments = new ArrayList<>();
    private List<FollowedAuthorSummary> followedAuthors = new ArrayList<>();

    public int getLikedPostCount() {
        return likedPostCount;
    }

    public void setLikedPostCount(int likedPostCount) {
        this.likedPostCount = likedPostCount;
    }

    public int getFavoritePostCount() {
        return favoritePostCount;
    }

    public void setFavoritePostCount(int favoritePostCount) {
        this.favoritePostCount = favoritePostCount;
    }

    public int getCommentCount() {
        return commentCount;
    }

    public void setCommentCount(int commentCount) {
        this.commentCount = commentCount;
    }

    public int getFollowedAuthorCount() {
        return followedAuthorCount;
    }

    public void setFollowedAuthorCount(int followedAuthorCount) {
        this.followedAuthorCount = followedAuthorCount;
    }

    public int getPublishedPostCount() {
        return publishedPostCount;
    }

    public void setPublishedPostCount(int publishedPostCount) {
        this.publishedPostCount = publishedPostCount;
    }

    public List<NewsPost> getLikedPosts() {
        return likedPosts;
    }

    public void setLikedPosts(List<NewsPost> likedPosts) {
        this.likedPosts = likedPosts;
    }

    public List<NewsPost> getFavoritePosts() {
        return favoritePosts;
    }

    public void setFavoritePosts(List<NewsPost> favoritePosts) {
        this.favoritePosts = favoritePosts;
    }

    public List<NewsPost> getPublishedPosts() {
        return publishedPosts;
    }

    public void setPublishedPosts(List<NewsPost> publishedPosts) {
        this.publishedPosts = publishedPosts;
    }

    public List<NewsComment> getComments() {
        return comments;
    }

    public void setComments(List<NewsComment> comments) {
        this.comments = comments;
    }

    public List<FollowedAuthorSummary> getFollowedAuthors() {
        return followedAuthors;
    }

    public void setFollowedAuthors(List<FollowedAuthorSummary> followedAuthors) {
        this.followedAuthors = followedAuthors;
    }
}
