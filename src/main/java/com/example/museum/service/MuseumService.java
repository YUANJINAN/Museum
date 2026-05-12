package com.example.museum.service;

import com.example.museum.api.ApiException;
import com.example.museum.dto.*;
import com.example.museum.model.*;
import com.example.museum.repository.*;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class MuseumService {
    private final UserRepository userRepository;
    private final SessionRepository sessionRepository;
    private final KnowledgeRepository knowledgeRepository;
    private final NewsRepository newsRepository;
    private final CommentRepository commentRepository;
    private final LikeRepository likeRepository;
    private final FavoriteRepository favoriteRepository;
    private final FollowRepository followRepository;
    private final GraphRepository graphRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final ReportRepository reportRepository;
    private final CustomTemplateRepository customTemplateRepository;
    private final TalentProfileRepository talentProfileRepository;
    private final EnhancedCustomOrderRepository customOrderRepository;
    private final OpenAiCreativeService openAiCreativeService;
    private final AiImageTaskService aiImageTaskService;
    private final AiRateLimitService aiRateLimitService;
    private final LoginRateLimitService loginRateLimitService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private static final Set<String> ORDER_STATUS_SET = Set.of(
            "CREATED", "PAID", "SHIPPING", "FINISHED", "CANCELLED"
    );
    private static final Set<String> CUSTOM_ORDER_STATUS_SET = Set.of(
            "SUBMITTED", "MATCHED", "DESIGNING", "PRODUCING", "QUALITY_CHECK", "SHIPPED", "COMPLETED", "CANCELLED"
    );
    private static final int NEWS_ACTIVITY_LIMIT = 6;

    private final long tokenTtlHours;

    public MuseumService(
            UserRepository userRepository,
            SessionRepository sessionRepository,
            KnowledgeRepository knowledgeRepository,
            NewsRepository newsRepository,
            CommentRepository commentRepository,
            LikeRepository likeRepository,
            FavoriteRepository favoriteRepository,
            FollowRepository followRepository,
            GraphRepository graphRepository,
            ProductRepository productRepository,
            OrderRepository orderRepository,
            ReportRepository reportRepository,
            CustomTemplateRepository customTemplateRepository,
            TalentProfileRepository talentProfileRepository,
            EnhancedCustomOrderRepository customOrderRepository,
            OpenAiCreativeService openAiCreativeService,
            AiImageTaskService aiImageTaskService,
            AiRateLimitService aiRateLimitService,
            LoginRateLimitService loginRateLimitService,
            @Value("${app.auth.token-ttl-hours:168}") long tokenTtlHours
    ) {
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
        this.knowledgeRepository = knowledgeRepository;
        this.newsRepository = newsRepository;
        this.commentRepository = commentRepository;
        this.likeRepository = likeRepository;
        this.favoriteRepository = favoriteRepository;
        this.followRepository = followRepository;
        this.graphRepository = graphRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.reportRepository = reportRepository;
        this.customTemplateRepository = customTemplateRepository;
        this.talentProfileRepository = talentProfileRepository;
        this.customOrderRepository = customOrderRepository;
        this.openAiCreativeService = openAiCreativeService;
        this.aiImageTaskService = aiImageTaskService;
        this.aiRateLimitService = aiRateLimitService;
        this.loginRateLimitService = loginRateLimitService;
        this.tokenTtlHours = tokenTtlHours;
    }

    public UserView register(RegisterRequest request) {
        String username = request.getUsername() == null ? "" : request.getUsername().trim();
        if (username.isBlank()) {
            throw new ApiException(400, "Username required");
        }
        String email = normalizeNullable(request.getEmail());
        String phone = normalizeNullable(request.getPhone());
        validateUniqueContactForRegister(email, phone);
        userRepository.findByUsername(username).ifPresent(u -> {
            throw new ApiException(400, "Username already exists");
        });
        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setEmail(email);
        user.setPhone(phone);
        user.setDisplayName(username);
        user.setRole("USER");
        user.setStatus(1);
        Long id = userRepository.insert(user);
        user.setId(id);
        return toUserView(user);
    }

    public LoginResponse login(LoginRequest request) {
        return login(request, null);
    }

    public LoginResponse login(LoginRequest request, String clientIp) {
        String login = request.getUsername() == null ? "" : request.getUsername().trim();
        if (login.isBlank()) {
            throw new ApiException(400, "Username required");
        }
        loginRateLimitService.checkAllowed(login, clientIp);
        User user = resolveLoginUser(login);
        if (user == null) {
            loginRateLimitService.recordFailure(login, clientIp);
            throw new ApiException(400, "Invalid username or password");
        }
        if (user.getStatus() != null && user.getStatus() != 1) {
            loginRateLimitService.recordFailure(login, clientIp);
            throw new ApiException(403, "Account disabled");
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            loginRateLimitService.recordFailure(login, clientIp);
            throw new ApiException(400, "Invalid username or password");
        }
        loginRateLimitService.recordSuccess(login, clientIp);
        String token = generateToken();
        Session session = new Session();
        session.setUserId(user.getId());
        session.setToken(token);
        session.setExpiresAt(LocalDateTime.now().plusHours(tokenTtlHours));
        sessionRepository.insert(session);
        return new LoginResponse(token, toUserView(user));
    }

    public void logout(String token) {
        sessionRepository.deleteByToken(token);
    }

    @Transactional
    public void deleteAccount(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(404, "User not found"));
        if ("ADMIN".equalsIgnoreCase(user.getRole())) {
            throw new ApiException(400, "Admin account cannot be deleted here");
        }
        int deleted = userRepository.deleteById(userId);
        if (deleted <= 0) {
            throw new ApiException(404, "User not found");
        }
    }

    public UserView getUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(404, "User not found"));
        return toUserView(user);
    }

    public UserView updateProfile(Long userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(404, "User not found"));
        String passwordHash = null;
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            passwordHash = passwordEncoder.encode(request.getPassword());
        }
        String nextEmail = request.getEmail() == null ? user.getEmail() : normalizeNullable(request.getEmail());
        String nextPhone = request.getPhone() == null ? user.getPhone() : normalizeNullable(request.getPhone());
        String nextDisplayName = request.getDisplayName() == null ? user.getDisplayName() : normalizeNullable(request.getDisplayName());
        if (nextDisplayName == null || nextDisplayName.isBlank()) {
            nextDisplayName = user.getDisplayName();
        }
        validateUniqueContactForUpdate(userId, nextEmail, nextPhone);
        userRepository.updateProfile(
                userId,
                nextEmail,
                nextPhone,
                nextDisplayName,
                passwordHash
        );
        return getUser(userId);
    }

    public Long validateToken(String token) {
        return sessionRepository.findByToken(token)
                .filter(s -> s.getExpiresAt().isAfter(LocalDateTime.now()))
                .map(s -> {
                    sessionRepository.updateLastSeen(token);
                    return s.getUserId();
                })
                .orElse(null);
    }

    public boolean isAdmin(Long userId) {
        return userRepository.isAdmin(userId);
    }

    public List<KnowledgeCategory> listKnowledgeCategories() {
        return knowledgeRepository.listCategories();
    }

    public List<KnowledgeItem> listKnowledgeItems(String categoryCode, String keyword) {
        return knowledgeRepository.listItems(categoryCode, keyword);
    }

    public KnowledgeItem getKnowledgeItem(Long id) {
        return knowledgeRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "Item not found"));
    }

    public List<KnowledgeCategory> listKnowledgeCategoriesForAdmin() {
        return knowledgeRepository.listCategories();
    }

    public KnowledgeCategory createKnowledgeCategoryByAdmin(AdminKnowledgeCategoryRequest request) {
        String code = normalizeCategoryCode(request.getCode());
        String name = normalizeRequiredText(request.getName(), "Category name required");
        knowledgeRepository.findCategoryByCode(code).ifPresent(c -> {
            throw new ApiException(400, "Category code already exists");
        });
        KnowledgeCategory category = new KnowledgeCategory();
        category.setCode(code);
        category.setName(name);
        category.setSortOrder(request.getSortOrder() == null ? 0 : request.getSortOrder());
        Long id = knowledgeRepository.insertCategory(category);
        return knowledgeRepository.findCategoryById(id)
                .orElseThrow(() -> new ApiException(500, "Category create failed"));
    }

    public KnowledgeCategory updateKnowledgeCategoryByAdmin(Long id, AdminKnowledgeCategoryRequest request) {
        knowledgeRepository.findCategoryById(id)
                .orElseThrow(() -> new ApiException(404, "Category not found"));
        String code = normalizeCategoryCode(request.getCode());
        String name = normalizeRequiredText(request.getName(), "Category name required");
        knowledgeRepository.findCategoryByCodeExcludingId(code, id).ifPresent(c -> {
            throw new ApiException(400, "Category code already exists");
        });
        int updated = knowledgeRepository.updateCategory(id, code, name, request.getSortOrder());
        if (updated <= 0) {
            throw new ApiException(404, "Category not found");
        }
        return knowledgeRepository.findCategoryById(id)
                .orElseThrow(() -> new ApiException(404, "Category not found"));
    }

    @Transactional
    public void deleteKnowledgeCategoryByAdmin(Long id) {
        knowledgeRepository.findCategoryById(id)
                .orElseThrow(() -> new ApiException(404, "Category not found"));
        int updated = knowledgeRepository.deleteCategory(id);
        if (updated <= 0) {
            throw new ApiException(404, "Category not found");
        }
    }

    public AdminPageResult<KnowledgeItem> listKnowledgeItemsForAdminPaged(String categoryCode, String keyword, Integer page, Integer pageSize) {
        PageParams params = normalizePageParams(page, pageSize, 20, 100);
        String normalizedCode = categoryCode == null ? null : categoryCode.trim();
        String normalizedKeyword = keyword == null ? null : keyword.trim();
        long total = knowledgeRepository.countItems(normalizedCode, normalizedKeyword);
        List<KnowledgeItem> items = knowledgeRepository.listItemsPaged(
                normalizedCode,
                normalizedKeyword,
                params.offset(),
                params.pageSize()
        );
        return buildAdminPageResult(items, total, params.page(), params.pageSize());
    }

    public KnowledgeItem createKnowledgeItemByAdmin(AdminKnowledgeItemRequest request) {
        Long categoryId = request.getCategoryId();
        if (categoryId == null) {
            throw new ApiException(400, "Category required");
        }
        knowledgeRepository.findCategoryById(categoryId)
                .orElseThrow(() -> new ApiException(404, "Category not found"));
        KnowledgeItem item = new KnowledgeItem();
        item.setCategoryId(categoryId);
        item.setTitle(normalizeRequiredText(request.getTitle(), "Title required"));
        item.setImageUrl(normalizeNullable(request.getImageUrl()));
        item.setDescription(normalizeNullable(request.getDescription()));
        Long id = knowledgeRepository.insertItem(item);
        return getKnowledgeItem(id);
    }

    public KnowledgeItem updateKnowledgeItemByAdmin(Long id, AdminKnowledgeItemRequest request) {
        getKnowledgeItem(id);
        Long categoryId = request.getCategoryId();
        if (categoryId == null) {
            throw new ApiException(400, "Category required");
        }
        knowledgeRepository.findCategoryById(categoryId)
                .orElseThrow(() -> new ApiException(404, "Category not found"));
        int updated = knowledgeRepository.updateItem(
                id,
                categoryId,
                normalizeRequiredText(request.getTitle(), "Title required"),
                normalizeNullable(request.getImageUrl()),
                normalizeNullable(request.getDescription())
        );
        if (updated <= 0) {
            throw new ApiException(404, "Item not found");
        }
        return getKnowledgeItem(id);
    }

    @Transactional
    public void deleteKnowledgeItemByAdmin(Long id) {
        getKnowledgeItem(id);
        int updated = knowledgeRepository.deleteItem(id);
        if (updated <= 0) {
            throw new ApiException(404, "Item not found");
        }
    }

    public List<NewsPost> listNews(String type, String keyword, Long authorId) {
        return listNews(type, keyword, authorId, null);
    }

    public List<NewsPost> listNews(String type, String keyword, Long authorId, Long viewerId) {
        List<NewsPost> posts = newsRepository.listPosts(type, keyword, authorId);
        applyNewsViewerState(posts, viewerId);
        return posts;
    }

    public List<NewsPost> listNewsForAdmin(String type, String keyword, Integer limit) {
        return newsRepository.listPosts(type, keyword, null, normalizeLimit(limit, 100, 200));
    }

    public AdminPageResult<NewsPost> listNewsForAdminPaged(String type, String keyword, Integer page, Integer pageSize) {
        PageParams params = normalizePageParams(page, pageSize, 20, 100);
        long total = newsRepository.countPosts(type, keyword, null);
        List<NewsPost> items = newsRepository.listPostsPaged(type, keyword, null, params.offset(), params.pageSize());
        return buildAdminPageResult(items, total, params.page(), params.pageSize());
    }

    public NewsPost createNews(Long userId, NewsCreateRequest request) {
        NewsPost post = new NewsPost();
        post.setAuthorId(userId);
        post.setType(request.getType() == null ? "latest" : request.getType());
        post.setTitle(request.getTitle());
        post.setContent(request.getContent());
        post.setTags(request.getTags());
        Long id = newsRepository.insert(post);
        return newsRepository.findById(id).orElseThrow(() -> new ApiException(404, "Post not found"));
    }

    public NewsPost updateNews(Long userId, Long postId, NewsUpdateRequest request) {
        NewsPost post = newsRepository.findById(postId)
                .orElseThrow(() -> new ApiException(404, "Post not found"));
        if (!post.getAuthorId().equals(userId)) {
            throw new ApiException(401, "No permission");
        }
        newsRepository.update(
                postId,
                request.getTitle() == null ? post.getTitle() : request.getTitle(),
                request.getContent() == null ? post.getContent() : request.getContent(),
                request.getTags() == null ? post.getTags() : request.getTags(),
                request.getType() == null ? post.getType() : request.getType()
        );
        return newsRepository.findById(postId).orElseThrow(() -> new ApiException(404, "Post not found"));
    }

    public void deleteNews(Long userId, Long postId) {
        NewsPost post = newsRepository.findById(postId)
                .orElseThrow(() -> new ApiException(404, "Post not found"));
        if (!post.getAuthorId().equals(userId)) {
            throw new ApiException(401, "No permission");
        }
        newsRepository.delete(postId);
    }

    public void deleteNewsByAdmin(Long postId) {
        newsRepository.findById(postId).orElseThrow(() -> new ApiException(404, "Post not found"));
        newsRepository.delete(postId);
    }

    public NewsPost updateNewsByAdmin(Long postId, NewsUpdateRequest request) {
        NewsPost post = newsRepository.findById(postId)
                .orElseThrow(() -> new ApiException(404, "Post not found"));
        newsRepository.update(
                postId,
                request.getTitle() == null ? post.getTitle() : request.getTitle(),
                request.getContent() == null ? post.getContent() : request.getContent(),
                request.getTags() == null ? post.getTags() : request.getTags(),
                request.getType() == null ? post.getType() : request.getType()
        );
        return newsRepository.findById(postId).orElseThrow(() -> new ApiException(404, "Post not found"));
    }

    public List<NewsComment> listComments(Long postId) {
        return commentRepository.listByPostId(postId);
    }

    @Transactional
    public NewsComment addComment(Long userId, Long postId, CommentRequest request) {
        newsRepository.findById(postId).orElseThrow(() -> new ApiException(404, "Post not found"));
        Long id = commentRepository.insert(postId, userId, request.getContent());
        newsRepository.incrementComment(postId, 1);
        return commentRepository.listByPostId(postId).stream()
                .filter(c -> c.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new ApiException(404, "Comment not found"));
    }

    @Transactional
    public ToggleResponse toggleLike(Long userId, Long postId) {
        newsRepository.findById(postId).orElseThrow(() -> new ApiException(404, "Post not found"));
        boolean exists = likeRepository.exists(postId, userId);
        if (exists) {
            likeRepository.delete(postId, userId);
            newsRepository.incrementLike(postId, -1);
        } else {
            likeRepository.insert(postId, userId);
            newsRepository.incrementLike(postId, 1);
        }
        int count = newsRepository.findById(postId).map(NewsPost::getLikeCount).orElse(0);
        return new ToggleResponse(!exists, count);
    }

    @Transactional
    public ToggleResponse toggleFavorite(Long userId, Long postId) {
        newsRepository.findById(postId).orElseThrow(() -> new ApiException(404, "Post not found"));
        boolean exists = favoriteRepository.exists(postId, userId);
        if (exists) {
            favoriteRepository.delete(postId, userId);
            newsRepository.incrementFavorite(postId, -1);
        } else {
            favoriteRepository.insert(postId, userId);
            newsRepository.incrementFavorite(postId, 1);
        }
        int count = newsRepository.findById(postId).map(NewsPost::getFavoriteCount).orElse(0);
        return new ToggleResponse(!exists, count);
    }

    public ToggleResponse toggleFollow(Long userId, Long authorId) {
        if (userId.equals(authorId)) {
            throw new ApiException(400, "Cannot follow yourself");
        }
        userRepository.findById(authorId).orElseThrow(() -> new ApiException(404, "User not found"));
        boolean exists = followRepository.exists(userId, authorId);
        if (exists) {
            followRepository.delete(userId, authorId);
        } else {
            followRepository.insert(userId, authorId);
        }
        return new ToggleResponse(!exists, followRepository.countFollowers(authorId));
    }

    public NewsActivityResponse getNewsActivity(Long userId) {
        NewsActivityResponse response = new NewsActivityResponse();
        List<NewsPost> likedPosts = newsRepository.listPostsLikedByUser(userId, NEWS_ACTIVITY_LIMIT);
        List<NewsPost> favoritePosts = newsRepository.listPostsFavoritedByUser(userId, NEWS_ACTIVITY_LIMIT);
        List<NewsPost> publishedPosts = newsRepository.listPosts(null, null, userId, NEWS_ACTIVITY_LIMIT);
        applyNewsViewerState(likedPosts, userId);
        applyNewsViewerState(favoritePosts, userId);
        applyNewsViewerState(publishedPosts, userId);
        response.setLikedPosts(likedPosts);
        response.setFavoritePosts(favoritePosts);
        response.setPublishedPosts(publishedPosts);
        response.setComments(commentRepository.listByUserId(userId, NEWS_ACTIVITY_LIMIT));
        response.setFollowedAuthors(followRepository.listFollowedAuthors(userId, NEWS_ACTIVITY_LIMIT));
        response.setLikedPostCount(likeRepository.countByUser(userId));
        response.setFavoritePostCount(favoriteRepository.countByUser(userId));
        response.setCommentCount(commentRepository.countByUserId(userId));
        response.setFollowedAuthorCount(followRepository.countByFollower(userId));
        response.setPublishedPostCount((int) newsRepository.countPosts(null, null, userId));
        return response;
    }

    public GraphResponse getGraph() {
        List<GraphNode> mergedNodes = mergeGraphNodes(graphRepository.listNodes());
        List<GraphEdge> mergedEdges = mergeGraphEdges(mergedNodes, graphRepository.listEdges());
        return new GraphResponse(mergedNodes, mergedEdges);
    }

    private List<GraphNode> mergeGraphNodes(List<GraphNode> repositoryNodes) {
        List<GraphNode> merged = new ArrayList<>();
        Map<String, GraphNode> nodeByLabel = new LinkedHashMap<>();
        long nextId = 1L;
        for (GraphNode node : repositoryNodes) {
            if (node == null) {
                continue;
            }
            GraphNode copy = copyGraphNode(node);
            merged.add(copy);
            String key = normalizeGraphLabel(copy.getLabel());
            if (!key.isBlank()) {
                nodeByLabel.put(key, copy);
            }
            if (copy.getId() != null) {
                nextId = Math.max(nextId, copy.getId() + 1);
            }
        }

        for (GraphNode curatedNode : buildCuratedGraphNodes()) {
            String key = normalizeGraphLabel(curatedNode.getLabel());
            GraphNode existing = nodeByLabel.get(key);
            if (existing == null) {
                GraphNode copy = copyGraphNode(curatedNode);
                copy.setId(nextId++);
                merged.add(copy);
                nodeByLabel.put(key, copy);
                continue;
            }
            if ((existing.getNodeType() == null || existing.getNodeType().isBlank())
                    && curatedNode.getNodeType() != null && !curatedNode.getNodeType().isBlank()) {
                existing.setNodeType(curatedNode.getNodeType());
            }
            if ((existing.getDescription() == null || existing.getDescription().isBlank())
                    && curatedNode.getDescription() != null && !curatedNode.getDescription().isBlank()) {
                existing.setDescription(curatedNode.getDescription());
            }
        }
        return merged;
    }

    private List<GraphEdge> mergeGraphEdges(List<GraphNode> nodes, List<GraphEdge> repositoryEdges) {
        List<GraphEdge> merged = new ArrayList<>();
        Map<Long, GraphNode> nodeById = new HashMap<>();
        Map<String, GraphNode> nodeByLabel = new HashMap<>();
        Set<String> edgeKeys = new HashSet<>();
        long nextId = 1L;

        for (GraphNode node : nodes) {
            if (node == null || node.getId() == null) {
                continue;
            }
            nodeById.put(node.getId(), node);
            String key = normalizeGraphLabel(node.getLabel());
            if (!key.isBlank()) {
                nodeByLabel.put(key, node);
            }
        }

        for (GraphEdge edge : repositoryEdges) {
            if (edge == null) {
                continue;
            }
            GraphEdge copy = copyGraphEdge(edge);
            if (copy.getSourceId() != null && copy.getTargetId() != null) {
                GraphNode source = nodeById.get(copy.getSourceId());
                GraphNode target = nodeById.get(copy.getTargetId());
                if (source != null && target != null) {
                    edgeKeys.add(buildGraphEdgeKey(source.getLabel(), copy.getRelation(), target.getLabel()));
                }
            }
            if (copy.getId() != null) {
                nextId = Math.max(nextId, copy.getId() + 1);
            }
            merged.add(copy);
        }

        for (String[] edgeSpec : buildCuratedGraphEdgeSpecs()) {
            GraphNode source = nodeByLabel.get(normalizeGraphLabel(edgeSpec[0]));
            GraphNode target = nodeByLabel.get(normalizeGraphLabel(edgeSpec[1]));
            if (source == null || target == null) {
                continue;
            }
            String relation = edgeSpec[2];
            String key = buildGraphEdgeKey(source.getLabel(), relation, target.getLabel());
            if (!edgeKeys.add(key)) {
                continue;
            }
            GraphEdge edge = new GraphEdge();
            edge.setId(nextId++);
            edge.setSourceId(source.getId());
            edge.setTargetId(target.getId());
            edge.setRelation(relation);
            merged.add(edge);
        }
        return merged;
    }

    private List<GraphNode> buildCuratedGraphNodes() {
        return List.of(
                graphNode(null, "汴京", "place", "北宋都城，也是漕运、商贸与城市生活高度集中的核心空间。"),
                graphNode(null, "临安", "place", "南宋都城，延续并发展了精致的城市消费与雅集文化。"),
                graphNode(null, "《清明上河图》", "culture", "以长卷方式呈现汴京近郊到城内的交通、交易与市井百态。"),
                graphNode(null, "虹桥漕运", "topic", "舟船、码头与桥梁共同构成宋代水陆转换的关键场景。"),
                graphNode(null, "酒肆茶坊", "place", "宋代城市中常见的社交消费空间，也是点茶与宴饮的重要场所。"),
                graphNode(null, "瓦舍勾栏", "culture", "杂剧、说唱、百戏等活动集中展开的城市娱乐空间。"),
                graphNode(null, "市井百业", "culture", "商贩、脚夫、船工、店家与手工业者共同构成繁密分工网络。"),
                graphNode(null, "宋式雅集", "culture", "焚香、点茶、挂画、插花等活动组合出的文人社交场景。"),
                graphNode(null, "文人审美", "culture", "崇尚含蓄、简静与自然趣味，影响器物、空间与社交礼法。"),
                graphNode(null, "节序游赏", "culture", "节庆、夜游、赏花和市集活动共同塑造了城市公共生活节奏。"),
                graphNode(null, "赵佶", "people", "北宋徽宗，推动点茶、绘画与器物审美在宫廷和士人间传播。"),
                graphNode(null, "海上贸易", "culture", "海外交流拓展了宋代瓷器、香药与城市消费的流通半径。"),
                graphNode(null, "御街夜市", "place", "灯火、食肆与杂卖延续到夜间，体现宋代城市商业的时间延展。"),
                graphNode(null, "舟楫码头", "place", "连接漕运、行旅与货物流通的码头空间，是城市经济的重要水路节点。"),
                graphNode(null, "书肆坊刻", "culture", "书籍刊刻、图像印制与阅读活动交织，推动了宋代知识与审美传播。"),
                graphNode(null, "行会作坊", "culture", "同业组织与手工作坊协同运作，支撑城市生产和定制供给。"),
                graphNode(null, "蹴鞠百戏", "culture", "蹴鞠、杂技、说唱与百戏同场出现，体现公共娱乐的高度活跃。"),
                graphNode(null, "岁时节令", "culture", "元宵、寒食、端午、中秋等节令串联起城市消费与游赏活动。"),
                graphNode(null, "西湖游赏", "place", "临安以西湖为核心的游赏空间，兼具舟游、宴饮与诗会功能。"),
                graphNode(null, "香事焚香", "culture", "焚香、试香与香席陈设构成宋人日常雅趣与礼仪实践。"),
                graphNode(null, "插花清供", "culture", "折枝花木、瓶器与案头陈设组成清雅的室内观赏体系。"),
                graphNode(null, "文房器玩", "culture", "砚屏、笔山、茶具与小型陈设共同塑造案头生活美学。"),
                graphNode(null, "香药贸易", "topic", "香料、药材与外来物产的流通网络，连接港口、商路与都市消费。"),
                graphNode(null, "宋代饮食", "culture", "面食、羹汤、果子与时令小食构成丰富的城市日常饮食景观。")
        );
    }

    private List<String[]> buildCuratedGraphEdgeSpecs() {
        return List.of(
                new String[]{"《清明上河图》", "汴京", "记录"},
                new String[]{"《清明上河图》", "虹桥漕运", "呈现"},
                new String[]{"《清明上河图》", "市井百业", "描绘"},
                new String[]{"汴京", "酒肆茶坊", "汇聚"},
                new String[]{"汴京", "瓦舍勾栏", "孕育"},
                new String[]{"汴京", "市井百业", "支撑"},
                new String[]{"临安", "宋式雅集", "延续"},
                new String[]{"虹桥漕运", "市井百业", "带动"},
                new String[]{"酒肆茶坊", "点茶", "承载"},
                new String[]{"瓦舍勾栏", "节序游赏", "活跃于"},
                new String[]{"点茶", "宋式雅集", "融入"},
                new String[]{"汝瓷", "文人审美", "体现"},
                new String[]{"木版年画", "节序游赏", "服务于"},
                new String[]{"打铁花", "节序游赏", "烘托"},
                new String[]{"赵佶", "点茶", "推动"},
                new String[]{"赵佶", "汝瓷", "影响"},
                new String[]{"宋式雅集", "文人审美", "体现"},
                new String[]{"海上贸易", "汝瓷", "传播"},
                new String[]{"海上贸易", "市井百业", "扩展"},
                new String[]{"酒肆茶坊", "市井百业", "嵌入"},
                new String[]{"汴京", "御街夜市", "延展"},
                new String[]{"汴京", "舟楫码头", "联通"},
                new String[]{"虹桥漕运", "舟楫码头", "汇入"},
                new String[]{"御街夜市", "宋代饮食", "汇聚"},
                new String[]{"酒肆茶坊", "宋代饮食", "呈现"},
                new String[]{"市井百业", "行会作坊", "组织"},
                new String[]{"市井百业", "书肆坊刻", "细分"},
                new String[]{"瓦舍勾栏", "蹴鞠百戏", "汇演"},
                new String[]{"节序游赏", "岁时节令", "围绕"},
                new String[]{"临安", "西湖游赏", "展开"},
                new String[]{"西湖游赏", "节序游赏", "融入"},
                new String[]{"宋式雅集", "香事焚香", "包含"},
                new String[]{"宋式雅集", "插花清供", "包含"},
                new String[]{"宋式雅集", "文房器玩", "陈设"},
                new String[]{"文人审美", "香事焚香", "规约"},
                new String[]{"文人审美", "插花清供", "润饰"},
                new String[]{"文人审美", "文房器玩", "影响"},
                new String[]{"海上贸易", "香药贸易", "推动"},
                new String[]{"香药贸易", "香事焚香", "供给"},
                new String[]{"海上贸易", "宋代饮食", "丰富"},
                new String[]{"书肆坊刻", "木版年画", "共享版刻"},
                new String[]{"书肆坊刻", "文房器玩", "丰富"},
                new String[]{"西湖游赏", "酒肆茶坊", "牵动"},
                new String[]{"御街夜市", "瓦舍勾栏", "带动"}
        );
    }

    private GraphNode graphNode(Long id, String label, String nodeType, String description) {
        GraphNode node = new GraphNode();
        node.setId(id);
        node.setLabel(label);
        node.setNodeType(nodeType);
        node.setDescription(description);
        return node;
    }

    private GraphNode copyGraphNode(GraphNode source) {
        GraphNode node = new GraphNode();
        node.setId(source.getId());
        node.setLabel(source.getLabel());
        node.setNodeType(source.getNodeType());
        node.setDescription(source.getDescription());
        return node;
    }

    private GraphEdge copyGraphEdge(GraphEdge source) {
        GraphEdge edge = new GraphEdge();
        edge.setId(source.getId());
        edge.setSourceId(source.getSourceId());
        edge.setTargetId(source.getTargetId());
        edge.setRelation(source.getRelation());
        return edge;
    }

    private String normalizeGraphLabel(String label) {
        return label == null ? "" : label.trim();
    }

    private String buildGraphEdgeKey(String sourceLabel, String relation, String targetLabel) {
        return normalizeGraphLabel(sourceLabel) + "|" + normalizeGraphLabel(relation) + "|" + normalizeGraphLabel(targetLabel);
    }

    private void applyNewsViewerState(List<NewsPost> posts, Long viewerId) {
        if (posts == null || posts.isEmpty()) {
            return;
        }
        if (viewerId == null) {
            for (NewsPost post : posts) {
                post.setLikedByCurrentUser(false);
                post.setFavoritedByCurrentUser(false);
                post.setFollowingAuthor(false);
            }
            return;
        }
        List<Long> postIds = new ArrayList<>();
        List<Long> authorIds = new ArrayList<>();
        Set<Long> seenPostIds = new HashSet<>();
        Set<Long> seenAuthorIds = new HashSet<>();
        for (NewsPost post : posts) {
            if (post.getId() != null && seenPostIds.add(post.getId())) {
                postIds.add(post.getId());
            }
            if (post.getAuthorId() != null && !viewerId.equals(post.getAuthorId()) && seenAuthorIds.add(post.getAuthorId())) {
                authorIds.add(post.getAuthorId());
            }
        }
        Set<Long> likedPostIds = likeRepository.listPostIdsByUser(viewerId, postIds);
        Set<Long> favoritePostIds = favoriteRepository.listPostIdsByUser(viewerId, postIds);
        Set<Long> followedAuthorIds = followRepository.listFolloweeIdsByFollower(viewerId, authorIds);
        for (NewsPost post : posts) {
            Long postId = post.getId();
            Long authorId = post.getAuthorId();
            post.setLikedByCurrentUser(postId != null && likedPostIds.contains(postId));
            post.setFavoritedByCurrentUser(postId != null && favoritePostIds.contains(postId));
            post.setFollowingAuthor(authorId != null && !viewerId.equals(authorId) && followedAuthorIds.contains(authorId));
        }
    }

    public AdminDashboardResponse getAdminDashboard() {
        AdminDashboardResponse resp = new AdminDashboardResponse();
        resp.setUserCount(userRepository.countUsers());
        resp.setKnowledgeItemCount(knowledgeRepository.countItems());
        resp.setNewsPostCount(newsRepository.countPosts());
        resp.setProductCount(productRepository.countProducts());
        resp.setOrderCount(orderRepository.countOrders());
        resp.setReportCount(reportRepository.countReports());
        resp.setGraphNodeCount(graphRepository.countNodes());
        resp.setGraphEdgeCount(graphRepository.countEdges());
        resp.setRecentPosts(newsRepository.listRecent(6));
        resp.setLowStockProducts(productRepository.listLowStock(6));
        resp.setRecentReports(reportRepository.listRecent(6));
        resp.setMonthlyTrend(buildMonthlyTrend(8));
        return resp;
    }

    public List<Product> listProducts(String type, String keyword) {
        return productRepository.listProducts(type, keyword);
    }

    public Product getProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "Product not found"));
    }

    public List<CustomProductTemplate> listCustomTemplates() {
        ensureCustomizationPlatformAvailable();
        return enrichCustomTemplates(customTemplateRepository.listActiveTemplates());
    }

    public CustomPlatformOverview getCustomPlatformOverview() {
        ensureCustomizationPlatformAvailable();
        CustomPlatformOverview overview = new CustomPlatformOverview();
        overview.setCapabilityCards(List.of(
                buildPlatformCard(
                        "AI\u8bbe\u8ba1\u5f15\u64ce",
                        "\u57fa\u4e8e\u5b8b\u97f5\u6587\u5316\u8bed\u6599\u751f\u6210\u6587\u521b\u547d\u540d\u3001\u8bbe\u8ba1\u6587\u6848\u548c\u89c6\u89c9\u63d0\u793a\u8bcd\u3002",
                        "\u652f\u6301\u6a21\u677f\u5b9a\u5236\u3001\u6279\u91cf\u521b\u610f\u8349\u6848\u8f93\u51fa\uff0c\u5e76\u4e3a\u4f20\u627f\u4eba\u63d0\u4f9b\u53ef\u6821\u5ba1\u7684\u8bbe\u8ba1\u8d77\u70b9\u3002"
                ),
                buildPlatformCard(
                        "\u6570\u5b57\u5316\u534f\u540c\u5e73\u53f0",
                        "\u6253\u901a\u6587\u5316\u77e5\u8bc6\u8d44\u6e90\u3001\u7528\u6237\u9700\u6c42\u3001\u8ba2\u5355\u6d41\u8f6c\u548c\u4eba\u624d\u5339\u914d\u3002",
                        "\u5c06\u6a21\u677f\u9009\u62e9\u3001\u9700\u6c42\u5efa\u6863\u3001\u4f20\u627f\u4eba\u5339\u914d\u3001\u5de5\u5320\u6d3e\u5355\u548c\u8fdb\u5ea6\u8ffd\u8e2a\u6574\u5408\u5230\u540c\u4e00\u5e73\u53f0\u3002"
                ),
                buildPlatformCard(
                        "\u6a21\u5757\u5316\u751f\u4ea7\u4f53\u7cfb",
                        "\u5c06\u590d\u6742\u5de5\u827a\u62c6\u89e3\u4e3a\u53ef\u57f9\u8bad\u3001\u53ef\u590d\u5236\u7684\u6807\u51c6\u6a21\u5757\u3002",
                        "\u5728\u4f20\u627f\u4eba\u628a\u5173\u4e0b\u63d0\u5347\u4ea4\u4ed8\u6548\u7387\uff0c\u5e76\u964d\u4f4e\u65b0\u5b66\u5458\u8fdb\u5165\u95e8\u69db\u3002"
                )
        ));
        overview.setAiPipeline(List.of(
                buildWorkflowStage("collect", "\u6587\u5316\u6570\u636e\u91c7\u96c6", "AI \u6570\u636e\u5c42", "\u6c47\u805a\u7eb9\u6837\u3001\u5668\u5f62\u3001\u8272\u5f69\u548c\u6545\u4e8b\u7d20\u6750\uff0c\u6784\u5efa\u53ef\u8c03\u7528\u7684\u6587\u5316\u8d44\u4ea7\u5e95\u5ea7\u3002", "\u591a\u6a21\u6001\u6587\u5316\u7d20\u6750\u5e93", "done"),
                buildWorkflowStage("train", "\u98ce\u683c\u6a21\u578b\u8bad\u7ec3", "\u6a21\u578b\u670d\u52a1", "\u63d0\u70bc\u5b8b\u97f5\u5ba1\u7f8e\u7279\u5f81\u4e0e\u5de5\u827a\u8bed\u8a00\uff0c\u6c89\u6dc0\u4e3a\u53ef\u590d\u7528\u7684\u751f\u6210\u89c4\u5219\u3002", "\u5b8b\u97f5\u98ce\u683c\u6807\u7b7e\u4e0e\u751f\u6210\u89c4\u5219", "done"),
                buildWorkflowStage("generate", "\u6279\u91cf\u65b9\u6848\u751f\u6210", "AIGC \u5f15\u64ce", "\u7ed3\u5408\u6a21\u677f\u3001\u573a\u666f\u548c\u4e0a\u4f20\u7d20\u6750\u751f\u6210\u6807\u9898\u5efa\u8bae\u3001\u6587\u6848\u548c\u56fe\u50cf\u63d0\u793a\u8bcd\u3002", "\u591a\u7248\u8bbe\u8ba1\u8349\u6848", "done"),
                buildWorkflowStage("refine", "\u4f20\u627f\u4eba\u6821\u5ba1", "\u4eba\u5de5\u6821\u5ba1", "\u7531\u4f20\u627f\u4eba\u7ed3\u5408\u6587\u5316\u51c6\u786e\u6027\u4e0e\u5de5\u827a\u53ef\u884c\u6027\u8fdb\u884c\u4e8c\u6b21\u4fee\u8ba2\u3002", "\u53ef\u6267\u884c\u8bbe\u8ba1\u65b9\u6848", "done")
        ));
        overview.setServicePipeline(List.of(
                buildWorkflowStage("template", "\u6a21\u677f\u9009\u578b", "\u7528\u6237\u7aef", "\u7528\u6237\u4ece\u6a21\u677f\u5de5\u574a\u4e2d\u9009\u62e9\u5408\u9002\u6a21\u677f\uff0c\u786e\u5b9a\u5b9a\u5236\u65b9\u5411\u3002", "\u6a21\u677f\u4e0e\u5de5\u827a\u65b9\u5411\u5df2\u786e\u8ba4", "done"),
                buildWorkflowStage("knowledge", "\u6587\u5316\u8d44\u6e90\u8054\u52a8", "\u8d44\u6e90\u5e93", "\u5e73\u53f0\u8054\u52a8\u76f8\u5173\u6587\u5316\u6545\u4e8b\u3001\u53c2\u8003\u8d44\u6599\u548c\u7d20\u6750\u5efa\u8bae\u3002", "\u6587\u5316\u4f9d\u636e\u5df2\u8865\u5145", "done"),
                buildWorkflowStage("demand", "\u9700\u6c42\u5efa\u6863", "\u6570\u5b57\u5e73\u53f0", "\u5c06\u521b\u610f\u8bf4\u660e\u3001\u7d20\u6750\u3001\u9884\u7b97\u4e0e\u6536\u8d27\u4fe1\u606f\u6574\u7406\u4e3a\u6807\u51c6\u5316\u8ba2\u5355\u3002", "\u5b9a\u5236\u8ba2\u5355\u5df2\u521b\u5efa", "done"),
                buildWorkflowStage("inheritor", "\u4f20\u627f\u4eba\u5339\u914d", "\u5339\u914d\u5f15\u64ce", "\u7cfb\u7edf\u6839\u636e\u6280\u827a\u7c7b\u578b\u548c\u5f53\u524d\u53ef\u7528\u6027\u5339\u914d\u4f20\u627f\u4eba\u8fdb\u884c\u65b9\u6848\u628a\u5173\u3002", "\u4f20\u627f\u4eba\u5df2\u786e\u8ba4", "done"),
                buildWorkflowStage("artisan", "\u5de5\u5320\u6d3e\u5355", "\u8c03\u5ea6\u4e2d\u5fc3", "\u7cfb\u7edf\u4f9d\u636e\u6280\u80fd\u6807\u7b7e\u548c\u8d1f\u8f7d\u60c5\u51b5\u5206\u914d\u5de5\u5320\u3002", "\u5de5\u5320\u4e0e\u6392\u4ea7\u5df2\u786e\u8ba4", "done"),
                buildWorkflowStage("tracking", "\u8fdb\u5ea6\u8ffd\u8e2a", "\u8ba2\u5355\u4e2d\u5fc3", "\u8bbe\u8ba1\u3001\u5236\u4f5c\u3001\u8d28\u68c0\u4e0e\u4ea4\u4ed8\u72b6\u6001\u5168\u7a0b\u53ef\u8ffd\u8e2a\u3002", "\u53ef\u8ffd\u8e2a\u670d\u52a1\u95ed\u73af", "done")
        ));
        overview.setModuleBlueprints(List.of(
                buildProductionBlueprint(
                        "blood-activating",
                        "\u6728\u7248\u5e74\u753b",
                        "\u5c06\u6d41\u7a0b\u62c6\u5206\u4e3a\u5e95\u7a3f\u3001\u523b\u7248\u3001\u5370\u5237\u3001\u4e0a\u8272\u548c\u88c5\u88f1\u7b49\u6a21\u5757\u3002",
                        List.of("\u5e95\u7a3f AIGC \u751f\u6210", "\u4f20\u627f\u4eba\u5ba1\u7a3f", "\u624b\u5de5\u523b\u7248", "\u673a\u5668\u5370\u5237", "\u624b\u5de5\u4e0a\u8272", "\u88c5\u88f1\u4ea4\u4ed8"),
                        "\u53ef\u590d\u7528\u7684\u5e74\u753b\u7248\u5f0f\u4e0e\u4ea4\u4ed8\u94fe\u8def",
                        "\u5b66\u5458\u53ef\u5148\u4ece\u5370\u5237\u3001\u4e0a\u8272\u7b49\u6a21\u5757\u5165\u624b\uff0c\u518d\u9010\u6b65\u5b66\u4e60\u523b\u7248\u3002"
                ),
                buildProductionBlueprint(
                        "heat-clearing",
                        "\u6c5d\u74f7",
                        "\u5c06\u5668\u578b\u3001\u91c9\u8272\u3001\u70e7\u5236\u548c\u4ea4\u4ed8\u6807\u51c6\u5316\u4e3a\u8fde\u7eed\u751f\u4ea7\u6b65\u9aa4\u3002",
                        List.of("\u5668\u578b\u8349\u56fe\u751f\u6210", "\u5ba1\u6837\u5b9a\u578b", "\u62c9\u576f\u4fee\u576f", "\u4e0a\u91c9\u63a7\u6e29", "\u70e7\u5236\u8d28\u68c0", "\u5305\u88c5\u4ea4\u4ed8"),
                        "\u5668\u578b\u4e0e\u91c9\u8272\u65b9\u6848\u5e93",
                        "\u4fdd\u7559\u6838\u5fc3\u5ba1\u6837\u73af\u8282\uff0c\u540c\u65f6\u964d\u4f4e\u65b0\u624b\u4e0a\u624b\u96be\u5ea6\u3002"
                ),
                buildProductionBlueprint(
                        "wind-dispelling",
                        "\u70b9\u8336",
                        "\u5c06\u793c\u76d2\u8bbe\u8ba1\u3001\u7eb9\u6837\u6821\u5ba1\u548c\u88c5\u914d\u6d41\u7a0b\u62c6\u6210\u534f\u540c\u6a21\u5757\u3002",
                        List.of("\u793c\u76d2\u7248\u5f0f\u751f\u6210", "\u4f20\u627f\u4eba\u6821\u5ba1", "\u7eb9\u6837\u5b9a\u7a3f", "\u5305\u88c5\u7ed3\u6784\u6253\u6837", "\u624b\u5de5\u88c5\u914d", "\u6210\u5957\u4ea4\u4ed8"),
                        "\u70b9\u8336\u793c\u76d2\u65b9\u6848",
                        "\u4fbf\u4e8e\u5148\u8bad\u7ec3\u5305\u88c5\u548c\u88c5\u914d\uff0c\u518d\u9010\u6b65\u8fdb\u5165\u6df1\u5c42\u6587\u5316\u8868\u8fbe\u3002"
                ),
                buildProductionBlueprint(
                        "tonic",
                        "\u6253\u94c1\u82b1",
                        "\u5c06\u89c6\u89c9\u63d0\u70bc\u3001\u6d77\u62a5\u6784\u56fe\u3001\u88c5\u9970\u4e0e\u5305\u88c5\u62c6\u6210\u53ef\u91cd\u590d\u6a21\u5757\u3002",
                        List.of("\u94c1\u82b1\u8f68\u8ff9\u751f\u6210", "\u6d77\u62a5\u6784\u56fe\u7b5b\u9009", "\u4f20\u627f\u4eba\u6821\u5ba1", "\u6570\u5b57\u5370\u5237", "\u624b\u5de5\u88c5\u9970", "\u5c01\u88c5\u4ea4\u4ed8"),
                        "\u9ad8\u51b2\u51fb\u89c6\u89c9\u6587\u521b\u65b9\u6848",
                        "\u4fbf\u4e8e\u4f20\u627f\u4eba\u4e0e\u5b66\u5458\u56f4\u7ed5\u5c0f\u6a21\u5757\u534f\u540c\u5236\u4f5c\u3002"
                )
        ));
        return overview;
    }

    public CustomAiDraftResponse generateCustomAiDraft(Long userId, CustomAiDraftRequest request) {
        ensureCustomizationPlatformAvailable();
        aiRateLimitService.acquireDraftPermit(userId);
        CustomProductTemplate template = customTemplateRepository.findById(request.getTemplateId())
                .map(this::enrichCustomTemplate)
                .orElseThrow(() -> new ApiException(404, "\u5b9a\u5236\u6a21\u677f\u4e0d\u5b58\u5728"));
        if (template.getStatus() != null && template.getStatus() != 1) {
            throw new ApiException(400, "\u5f53\u524d\u6a21\u677f\u6682\u4e0d\u53ef\u7528");
        }
        return openAiCreativeService.generateCreativeDraft(template, request);
    }

    public CustomAiImageTaskResponse submitCustomAiImageTask(Long userId, CustomAiImageRequest request) {
        ensureCustomizationPlatformAvailable();
        aiRateLimitService.acquireImagePermit(userId);
        CustomProductTemplate template = customTemplateRepository.findById(request.getTemplateId())
                .map(this::enrichCustomTemplate)
                .orElseThrow(() -> new ApiException(404, "\u5b9a\u5236\u6a21\u677f\u4e0d\u5b58\u5728"));
        if (template.getStatus() != null && template.getStatus() != 1) {
            throw new ApiException(400, "\u5f53\u524d\u6a21\u677f\u6682\u4e0d\u53ef\u7528");
        }
        CustomAiImageRequest taskRequest = copyCustomAiImageRequest(request);
        return aiImageTaskService.submit(userId, () -> openAiCreativeService.generateCreativeImage(template, taskRequest));
    }

    public CustomAiImageTaskResponse getCustomAiImageTask(Long userId, String taskId) {
        ensureCustomizationPlatformAvailable();
        return aiImageTaskService.getTask(userId, taskId);
    }

    @Transactional
    public CustomOrder createCustomOrder(Long userId, CustomOrderCreateRequest request) {
        ensureCustomizationPlatformAvailable();
        if (userId == null) {
            throw new ApiException(401, "Unauthorized");
        }
        int quantity = request.getQuantity() == null || request.getQuantity() <= 0 ? 1 : request.getQuantity();
        if (quantity > 20) {
            throw new ApiException(400, "\u5b9a\u5236\u6570\u91cf\u4e0d\u80fd\u8d85\u8fc7 20 \u4ef6");
        }
        CustomProductTemplate template = customTemplateRepository.findById(request.getTemplateId())
                .orElseThrow(() -> new ApiException(404, "\u5b9a\u5236\u6a21\u677f\u4e0d\u5b58\u5728"));
        if (template.getStatus() != null && template.getStatus() != 1) {
            throw new ApiException(400, "\u5f53\u524d\u6a21\u677f\u6682\u4e0d\u53ef\u7528");
        }

    CustomOrder order = new CustomOrder();
    order.setUserId(userId);
    order.setTemplateId(template.getId());
    order.setTemplateName(template.getName());
    order.setCategoryId(template.getCategoryId());
    order.setCategoryCode(template.getCategoryCode());
    order.setCategoryName(template.getCategoryName());
        order.setCustomTitle(normalizeRequiredText(request.getCustomTitle(), "\u4f5c\u54c1\u540d\u79f0\u4e0d\u80fd\u4e3a\u7a7a"));
        order.setCulturalIdea(normalizeRequiredText(request.getCulturalIdea(), "\u6587\u5316\u521b\u610f\u8bf4\u660e\u4e0d\u80fd\u4e3a\u7a7a"));
        order.setCulturalElements(normalizeRequiredText(request.getCulturalElements(), "\u6587\u5316\u5143\u7d20\u4e0d\u80fd\u4e3a\u7a7a"));
        order.setAssetDescription(normalizeRequiredText(request.getAssetDescription(), "\u7d20\u6750\u8bf4\u660e\u4e0d\u80fd\u4e3a\u7a7a"));
    order.setColorScheme(normalizeNullable(request.getColorScheme()));
    order.setSizeNote(normalizeNullable(request.getSizeNote()));
    order.setBudget(request.getBudget());
    order.setQuantity(quantity);
        order.setReceiverName(normalizeRequiredText(request.getReceiverName(), "\u6536\u8d27\u4eba\u4e0d\u80fd\u4e3a\u7a7a"));
        order.setReceiverPhone(normalizeRequiredText(request.getReceiverPhone(), "\u8054\u7cfb\u7535\u8bdd\u4e0d\u80fd\u4e3a\u7a7a"));
        order.setReceiverAddress(normalizeRequiredText(request.getReceiverAddress(), "\u6536\u8d27\u5730\u5740\u4e0d\u80fd\u4e3a\u7a7a"));
    order.setAiTitleSuggestion(normalizeNullable(request.getAiTitleSuggestion()));
    order.setAiSellingCopy(normalizeNullable(request.getAiSellingCopy()));
    order.setAiDesignPrompt(normalizeNullable(request.getAiDesignPrompt()));
    order.setAiCraftPrompt(normalizeNullable(request.getAiCraftPrompt()));
    order.setAiPackagingSuggestion(normalizeNullable(request.getAiPackagingSuggestion()));
    order.setAiKeywords(normalizeKeywordList(request.getAiKeywords()));
    order.setAiModel(normalizeNullable(request.getAiModel()));
    order.setAiRequestId(normalizeNullable(request.getAiRequestId()));
    order.setAiImagePrompt(normalizeNullable(request.getAiImagePrompt()));
    order.setAiImageRevisedPrompt(normalizeNullable(request.getAiImageRevisedPrompt()));
    order.setAiImageDataUrl(normalizeNullable(request.getAiImageDataUrl()));
    order.setAiImageModel(normalizeNullable(request.getAiImageModel()));
    order.setAiImageRequestId(normalizeNullable(request.getAiImageRequestId()));
    BigDecimal basePrice = template.getBasePrice() == null ? BigDecimal.ZERO : template.getBasePrice();
    order.setEstimatedPrice(basePrice.multiply(BigDecimal.valueOf(quantity)));

    TalentProfile inheritor = talentProfileRepository.findBestMatch("INHERITOR", template.getCategoryId()).orElse(null);
    TalentProfile artisan = talentProfileRepository.findBestMatch("ARTISAN", template.getCategoryId()).orElse(null);
    applyCustomOrderMatching(order, template, inheritor, artisan);

        Long id = insertCustomOrderWithRetry(order);
        return enrichCustomOrder(customOrderRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "\u5b9a\u5236\u8ba2\u5355\u4e0d\u5b58\u5728")));
    }

    public List<CustomOrder> listMyCustomOrders(Long userId) {
        ensureCustomizationPlatformAvailable();
        if (userId == null) {
            throw new ApiException(401, "Unauthorized");
        }
        return enrichCustomOrders(customOrderRepository.listByUser(userId));
    }

    public AdminPageResult<CustomOrder> listCustomOrdersForAdminPaged(String status, Integer page, Integer pageSize) {
        ensureCustomizationPlatformAvailable();
        String normalizedStatus = normalizeNullable(status);
        if (normalizedStatus != null) {
            normalizedStatus = normalizedStatus.toUpperCase();
            if (!CUSTOM_ORDER_STATUS_SET.contains(normalizedStatus)) {
                throw new ApiException(400, "\u5b9a\u5236\u8ba2\u5355\u72b6\u6001\u4e0d\u5408\u6cd5");
            }
        }
    PageParams params = normalizePageParams(page, pageSize, 20, 100);
    long total = customOrderRepository.countOrders(normalizedStatus);
    List<CustomOrder> items = enrichCustomOrders(customOrderRepository.listAllPaged(normalizedStatus, params.offset(), params.pageSize()));
    return buildAdminPageResult(items, total, params.page(), params.pageSize());
}

    @Transactional
    public CustomOrder updateCustomOrderStatusByAdmin(Long orderId, String status) {
        ensureCustomizationPlatformAvailable();
        String normalized = normalizeCustomOrderStatus(status);
        if (!CUSTOM_ORDER_STATUS_SET.contains(normalized)) {
            throw new ApiException(400, "\u5b9a\u5236\u8ba2\u5355\u72b6\u6001\u4e0d\u5408\u6cd5");
        }
        CustomOrder current = customOrderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(404, "\u5b9a\u5236\u8ba2\u5355\u4e0d\u5b58\u5728"));
    String currentStatus = normalizeCustomOrderStatus(current.getStatus());
        if (normalized.equals(currentStatus)) {
            return current;
        }
        if ("COMPLETED".equals(currentStatus) || "CANCELLED".equals(currentStatus)) {
            throw new ApiException(400, "\u5b9a\u5236\u8ba2\u5355\u5df2\u7ed3\u675f\uff0c\u4e0d\u80fd\u7ee7\u7eed\u64cd\u4f5c");
        }
    boolean allowed = switch (currentStatus) {
        case "SUBMITTED" -> "MATCHED".equals(normalized) || "CANCELLED".equals(normalized);
        case "MATCHED" -> "DESIGNING".equals(normalized) || "CANCELLED".equals(normalized);
        case "DESIGNING" -> "PRODUCING".equals(normalized) || "CANCELLED".equals(normalized);
        case "PRODUCING" -> "QUALITY_CHECK".equals(normalized) || "CANCELLED".equals(normalized);
        case "QUALITY_CHECK" -> "SHIPPED".equals(normalized) || "CANCELLED".equals(normalized);
        case "SHIPPED" -> "COMPLETED".equals(normalized);
        default -> false;
        };
        if (!allowed) {
            throw new ApiException(400, "\u5b9a\u5236\u8ba2\u5355\u72b6\u6001\u6d41\u8f6c\u4e0d\u5408\u6cd5");
        }
        if ("MATCHED".equals(normalized)
                && (current.getInheritorUserId() == null || current.getArtisanUserId() == null)) {
            throw new ApiException(400, "\u5f53\u524d\u8ba2\u5355\u5c1a\u672a\u5b8c\u6210\u4f20\u627f\u4eba\u548c\u5de5\u5320\u5339\u914d");
        }
        int updated = customOrderRepository.updateStatus(orderId, normalized);
        if (updated <= 0) {
            throw new ApiException(404, "\u5b9a\u5236\u8ba2\u5355\u4e0d\u5b58\u5728");
        }
        return enrichCustomOrder(customOrderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(404, "\u5b9a\u5236\u8ba2\u5355\u4e0d\u5b58\u5728")));
    }

    @Transactional
    public CustomOrder reassignCustomOrderArtisanByAdmin(Long orderId, Long artisanUserId) {
        ensureCustomizationPlatformAvailable();
        CustomOrder current = customOrderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(404, "\u5b9a\u5236\u8ba2\u5355\u4e0d\u5b58\u5728"));
        String currentStatus = normalizeCustomOrderStatus(current.getStatus());
        if ("COMPLETED".equals(currentStatus) || "CANCELLED".equals(currentStatus)) {
            throw new ApiException(400, "\u5b9a\u5236\u8ba2\u5355\u5df2\u7ed3\u675f\uff0c\u4e0d\u80fd\u7ee7\u7eed\u64cd\u4f5c");
        }

    TalentProfile artisan;
    if (artisanUserId == null) {
        artisan = talentProfileRepository.findBestMatch("ARTISAN", current.getCategoryId()).orElse(null);
        } else {
            artisan = talentProfileRepository.findByUserAndTypeAndCategory(artisanUserId, "ARTISAN", current.getCategoryId())
                    .orElseThrow(() -> new ApiException(404, "\u5f53\u524d\u6280\u827a\u4e0b\u672a\u627e\u5230\u6307\u5b9a\u5de5\u5320"));
        }

    String artisanName = artisan == null ? null : displayTalentName(artisan);
    String nextStatus = currentStatus;
    if (current.getInheritorUserId() != null && artisan != null && "SUBMITTED".equals(currentStatus)) {
        nextStatus = "MATCHED";
    } else if (artisan == null && !currentStatus.isBlank()
            && !"DESIGNING".equals(currentStatus)
            && !"PRODUCING".equals(currentStatus)
            && !"QUALITY_CHECK".equals(currentStatus)
            && !"SHIPPED".equals(currentStatus)) {
        nextStatus = "SUBMITTED";
    }

    int updated = customOrderRepository.updateArtisanAssignment(
            orderId,
            artisan == null ? null : artisan.getUserId(),
            artisanName,
            buildCustomMatchingNote(current.getCategoryName(), current.getInheritorName(), artisanName),
            nextStatus
        );
        if (updated <= 0) {
            throw new ApiException(404, "\u5b9a\u5236\u8ba2\u5355\u4e0d\u5b58\u5728");
        }
        return enrichCustomOrder(customOrderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(404, "\u5b9a\u5236\u8ba2\u5355\u4e0d\u5b58\u5728")));
    }

    @Transactional
    public Order createOrder(Long userId, OrderCreateRequest request) {
        if (userId == null) {
            throw new ApiException(401, "Unauthorized");
        }
        int qty = request.getQuantity() == null || request.getQuantity() <= 0 ? 1 : request.getQuantity();
        if (qty > 100) {
            throw new ApiException(400, "Quantity cannot exceed 100");
        }
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new ApiException(404, "Product not found"));
        if (product.getStatus() != null && product.getStatus() != 1) {
            throw new ApiException(400, "Product is unavailable");
        }
        int updated = productRepository.decreaseStock(product.getId(), qty);
        if (updated <= 0) {
            throw new ApiException(400, "Insufficient stock");
        }
        Order order = new Order();
        order.setUserId(userId);
        order.setProductId(product.getId());
        order.setProductName(product.getName());
        order.setPrice(product.getPrice().multiply(BigDecimal.valueOf(qty)));
        order.setQuantity(qty);
        order.setReceiverName(request.getReceiverName() == null ? "" : request.getReceiverName().trim());
        order.setReceiverPhone(request.getReceiverPhone() == null ? "" : request.getReceiverPhone().trim());
        order.setReceiverAddress(request.getReceiverAddress() == null ? "" : request.getReceiverAddress().trim());
        order.setStatus("CREATED");
        Long id = insertOrderWithRetry(order);
        order.setId(id);
        return order;
    }

    public List<Order> listOrders(Long userId) {
        return orderRepository.listByUser(userId);
    }

    @Transactional
    public Order payOrderByUser(Long userId, Long orderId) {
        Order order = ensureOrderOwner(userId, orderId);
        String currentStatus = normalizeOrderStatus(order.getStatus());
        if (!"CREATED".equals(currentStatus)) {
            throw new ApiException(400, "Only CREATED order can be paid");
        }
        int updated = orderRepository.updateStatusIfCurrent(orderId, "PAID", "CREATED");
        if (updated <= 0) {
            throw new ApiException(409, "Order status changed, please refresh");
        }
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(404, "Order not found"));
    }

    @Transactional
    public Order cancelOrderByUser(Long userId, Long orderId) {
        Order order = ensureOrderOwner(userId, orderId);
        String currentStatus = normalizeOrderStatus(order.getStatus());
        if (!"CREATED".equals(currentStatus) && !"PAID".equals(currentStatus)) {
            throw new ApiException(400, "Current order cannot be cancelled");
        }
        int updated = orderRepository.updateStatusIfCurrent(orderId, "CANCELLED", currentStatus);
        if (updated <= 0) {
            throw new ApiException(409, "Order status changed, please refresh");
        }
        productRepository.restoreStock(order.getProductId(), order.getQuantity() == null ? 1 : order.getQuantity());
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(404, "Order not found"));
    }

    public List<Order> listOrdersForAdmin(Integer limit) {
        return orderRepository.listAll(normalizeLimit(limit, 100, 200));
    }

    public AdminPageResult<Order> listOrdersForAdminPaged(Integer page, Integer pageSize) {
        PageParams params = normalizePageParams(page, pageSize, 20, 100);
        long total = orderRepository.countOrders();
        List<Order> items = orderRepository.listAllPaged(params.offset(), params.pageSize());
        return buildAdminPageResult(items, total, params.page(), params.pageSize());
    }

    @Transactional
    public Order updateOrderStatusByAdmin(Long orderId, String status) {
        String normalized = status == null ? "" : status.trim().toUpperCase();
        if (!ORDER_STATUS_SET.contains(normalized)) {
            throw new ApiException(400, "Invalid order status");
        }
        Order current = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(404, "Order not found"));
        String currentStatus = current.getStatus() == null ? "" : current.getStatus().trim().toUpperCase();
        if (normalized.equals(currentStatus)) {
            return current;
        }
        if ("CANCELLED".equals(currentStatus) || "FINISHED".equals(currentStatus)) {
            throw new ApiException(400, "Order status is finalized");
        }
        boolean allowed = switch (currentStatus) {
            case "CREATED" -> "PAID".equals(normalized) || "CANCELLED".equals(normalized);
            case "PAID" -> "SHIPPING".equals(normalized) || "CANCELLED".equals(normalized);
            case "SHIPPING" -> "FINISHED".equals(normalized) || "CANCELLED".equals(normalized);
            default -> false;
        };
        if (!allowed) {
            throw new ApiException(400, "Invalid order status transition");
        }
        int updated = orderRepository.updateStatus(orderId, normalized);
        if (updated <= 0) {
            throw new ApiException(404, "Order not found");
        }
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(404, "Order not found"));
    }

    public Long createReport(Long userId, ReportRequest request) {
        Report report = new Report();
        report.setReporterId(userId);
        report.setReportType(request.getReportType());
        report.setDetail(request.getDetail());
        report.setContact(request.getContact());
        return reportRepository.insert(report);
    }

    public List<Report> listReportsForAdmin(Integer limit) {
        return reportRepository.listAll(normalizeLimit(limit, 100, 200));
    }

    public AdminPageResult<Report> listReportsForAdminPaged(Integer page, Integer pageSize) {
        PageParams params = normalizePageParams(page, pageSize, 20, 100);
        long total = reportRepository.countReports();
        List<Report> items = reportRepository.listAllPaged(params.offset(), params.pageSize());
        return buildAdminPageResult(items, total, params.page(), params.pageSize());
    }

    @Transactional
    public void deleteReportByAdmin(Long reportId) {
        int updated = reportRepository.deleteById(reportId);
        if (updated <= 0) {
            throw new ApiException(404, "Report not found");
        }
    }

    public List<UserView> listUsersForAdmin(String keyword, Integer limit) {
        return userRepository.listUsers(keyword, normalizeLimit(limit, 100, 200)).stream()
                .map(this::toUserView)
                .toList();
    }

    public AdminPageResult<UserView> listUsersForAdminPaged(String keyword, Integer page, Integer pageSize) {
        PageParams params = normalizePageParams(page, pageSize, 20, 100);
        long total = userRepository.countUsers(keyword);
        List<UserView> items = userRepository.listUsers(keyword, params.offset(), params.pageSize()).stream()
                .map(this::toUserView)
                .toList();
        return buildAdminPageResult(items, total, params.page(), params.pageSize());
    }

    @Transactional
    public UserView updateUserStatusByAdmin(Long adminUserId, Long targetUserId, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new ApiException(400, "Invalid status");
        }
        if (adminUserId != null && adminUserId.equals(targetUserId) && status == 0) {
            throw new ApiException(400, "Cannot disable yourself");
        }
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ApiException(404, "User not found"));
        userRepository.updateStatus(targetUserId, status);
        if (status == 0 && "ADMIN".equalsIgnoreCase(target.getRole())) {
            userRepository.updateRole(targetUserId, "USER");
        }
        return getUser(targetUserId);
    }

    @Transactional
    public UserView updateUserRoleByAdmin(Long adminUserId, Long targetUserId, String role) {
        String normalized = role == null ? "" : role.trim().toUpperCase();
        if (!"ADMIN".equals(normalized) && !"USER".equals(normalized)) {
            throw new ApiException(400, "Invalid role");
        }
        if (adminUserId != null && adminUserId.equals(targetUserId) && "USER".equals(normalized)) {
            throw new ApiException(400, "Cannot demote yourself");
        }
        userRepository.findById(targetUserId)
                .orElseThrow(() -> new ApiException(404, "User not found"));
        int updated = userRepository.updateRole(targetUserId, normalized);
        if (updated <= 0) {
            throw new ApiException(400, "Role management is unavailable for current schema");
        }
        return getUser(targetUserId);
    }

    private UserView toUserView(User user) {
        UserView view = new UserView();
        view.setId(user.getId());
        view.setUsername(user.getUsername());
        view.setEmail(user.getEmail());
        view.setPhone(user.getPhone());
        view.setDisplayName(user.getDisplayName());
        view.setRole(user.getRole());
        view.setStatus(user.getStatus());
        view.setCreatedAt(user.getCreatedAt());
        return view;
    }

    private List<AdminMonthlyTrendPoint> buildMonthlyTrend(int months) {
        int size = Math.max(1, months);
        Map<String, Long> newsCounts = new HashMap<>(newsRepository.countByMonth(size));
        Map<String, Long> reportCounts = new HashMap<>(reportRepository.countByMonth(size));
        LocalDate startMonth = LocalDate.now().withDayOfMonth(1).minusMonths(size - 1L);
        DateTimeFormatter keyFormatter = DateTimeFormatter.ofPattern("yyyy-MM");
        DateTimeFormatter labelFormatter = DateTimeFormatter.ofPattern("M\u6708");
        List<AdminMonthlyTrendPoint> result = new ArrayList<>(size);
    for (int i = 0; i < size; i++) {
        LocalDate monthDate = startMonth.plusMonths(i);
        String key = monthDate.format(keyFormatter);
        AdminMonthlyTrendPoint point = new AdminMonthlyTrendPoint();
        point.setMonthKey(key);
        point.setMonthLabel(monthDate.format(labelFormatter));
        point.setNewsCount(newsCounts.getOrDefault(key, 0L));
        point.setReportCount(reportCounts.getOrDefault(key, 0L));
        result.add(point);
    }
    return result;
}

    private String generateToken() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private String generateOrderNo() {
        long now = System.currentTimeMillis();
        int random = (int) (Math.random() * 10_000);
        return String.format("OD%d%04d", now, random);
    }

    private String generateCustomOrderNo() {
        long now = System.currentTimeMillis();
        int random = (int) (Math.random() * 10_000);
        return String.format("CO%d%04d", now, random);
    }

    private Long insertOrderWithRetry(Order order) {
        for (int i = 0; i < 5; i++) {
            order.setOrderNo(generateOrderNo());
            try {
                return orderRepository.insert(order);
            } catch (DuplicateKeyException e) {
                // retry with a new order number
            }
        }
        throw new ApiException(500, "Failed to generate order number");
    }

    private Long insertCustomOrderWithRetry(CustomOrder order) {
        for (int i = 0; i < 5; i++) {
            order.setOrderNo(generateCustomOrderNo());
            try {
                return customOrderRepository.insert(order);
            } catch (DuplicateKeyException e) {
                // retry with a new custom order number
            }
        }
        throw new ApiException(500, "\u751f\u6210\u5b9a\u5236\u8ba2\u5355\u53f7\u5931\u8d25");
    }

    private Order ensureOrderOwner(Long userId, Long orderId) {
        if (userId == null) {
            throw new ApiException(401, "Unauthorized");
        }
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ApiException(404, "Order not found"));
        if (order.getUserId() == null || !order.getUserId().equals(userId)) {
            throw new ApiException(403, "No permission");
        }
        return order;
    }

    private String normalizeOrderStatus(String status) {
        return status == null ? "" : status.trim().toUpperCase();
    }

    private String normalizeCustomOrderStatus(String status) {
        return status == null ? "" : status.trim().toUpperCase();
    }

    private User resolveLoginUser(String login) {
        String normalized = login == null ? "" : login.trim();
        if (normalized.isBlank()) {
            return null;
        }
        Optional<User> byUsername = userRepository.findByUsername(normalized);
        if (byUsername.isPresent()) {
            return byUsername.get();
        }
        long emailCount = userRepository.countByEmail(normalized);
        if (emailCount > 1) {
            throw new ApiException(400, "Email is bound to multiple accounts, please use username");
        }
        if (emailCount == 1) {
            return userRepository.findByEmail(normalized).orElse(null);
        }
        long phoneCount = userRepository.countByPhone(normalized);
        if (phoneCount > 1) {
            throw new ApiException(400, "Phone is bound to multiple accounts, please use username");
        }
        if (phoneCount == 1) {
            return userRepository.findByPhone(normalized).orElse(null);
        }
        return null;
    }

    private void validateUniqueContactForRegister(String email, String phone) {
        if (email != null && userRepository.countByEmail(email) > 0) {
            throw new ApiException(400, "Email already exists");
        }
        if (phone != null && userRepository.countByPhone(phone) > 0) {
            throw new ApiException(400, "Phone already exists");
        }
    }

    private void validateUniqueContactForUpdate(Long userId, String email, String phone) {
        if (email != null && userRepository.countByEmailExcludeId(email, userId) > 0) {
            throw new ApiException(400, "Email already exists");
        }
        if (phone != null && userRepository.countByPhoneExcludeId(phone, userId) > 0) {
            throw new ApiException(400, "Phone already exists");
        }
    }

    private String normalizeNullable(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String normalizeRequiredText(String value, String errorMessage) {
        String normalized = normalizeNullable(value);
        if (normalized == null) {
            throw new ApiException(400, errorMessage);
        }
        return normalized;
    }

    private List<String> normalizeKeywordList(List<String> values) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }
        List<String> normalized = new ArrayList<>();
        for (String value : values) {
            String item = normalizeNullable(value);
            if (item != null && !normalized.contains(item)) {
                normalized.add(item);
            }
        }
        return normalized;
    }

    private CustomAiImageRequest copyCustomAiImageRequest(CustomAiImageRequest request) {
        CustomAiImageRequest copy = new CustomAiImageRequest();
        copy.setTemplateId(request.getTemplateId());
        copy.setCustomTitle(request.getCustomTitle());
        copy.setCulturalIdea(request.getCulturalIdea());
        copy.setCulturalElements(request.getCulturalElements());
        copy.setAssetDescription(request.getAssetDescription());
        copy.setColorScheme(request.getColorScheme());
        copy.setSizeNote(request.getSizeNote());
        copy.setPrompt(request.getPrompt());
        return copy;
    }

private void ensureCustomizationPlatformAvailable() {
    if (!customTemplateRepository.isSchemaAvailable()
            || !talentProfileRepository.isSchemaAvailable()
            || !customOrderRepository.isSchemaAvailable()) {
        throw new ApiException(400, "\u5b9a\u5236\u5e73\u53f0\u6570\u636e\u5e93\u672a\u521d\u59cb\u5316\uff0c\u8bf7\u5148\u6267\u884c db/upgrade_custom_platform.sql \u540e\u91cd\u542f\u5e94\u7528");
    }
}

private List<CustomProductTemplate> enrichCustomTemplates(List<CustomProductTemplate> templates) {
    return templates.stream()
            .map(this::enrichCustomTemplate)
            .toList();
}

private CustomProductTemplate enrichCustomTemplate(CustomProductTemplate template) {
    if (template == null) {
        return null;
    }
    String craftCode = normalizeNullable(template.getCategoryCode());
    String craftName = firstNonBlank(template.getCategoryName(), "\u5f53\u524d\u6280\u827a");
    template.setAiSummary(buildAiSummary(craftCode, craftName));
    template.setPlatformSummary("\u5e73\u53f0\u8054\u52a8 " + craftName + " \u77e5\u8bc6\u8d44\u6e90\u3001\u9700\u6c42\u5efa\u6863\u3001\u4f20\u627f\u4eba\u5339\u914d\u548c\u5de5\u5320\u6392\u4ea7\uff0c\u5f62\u6210\u53ef\u8ffd\u8e2a\u7684\u5b9a\u5236\u8ba2\u5355\u3002");
    template.setModularSummary(buildModularSummary(craftCode, craftName));
    template.setBatchCapabilities(buildBatchCapabilities(craftCode, craftName));
    template.setProductionModules(buildProductionModules(craftCode, craftName));
    return template;
}

private List<CustomOrder> enrichCustomOrders(List<CustomOrder> orders) {
    return orders.stream()
            .map(this::enrichCustomOrder)
            .toList();
}

private CustomOrder enrichCustomOrder(CustomOrder order) {
    if (order == null) {
        return null;
    }
    String craftCode = normalizeNullable(order.getCategoryCode());
    String craftName = firstNonBlank(order.getCategoryName(), "\u5f53\u524d\u6280\u827a");
    List<String> modules = buildProductionModules(craftCode, craftName);
    order.setModularSummary(buildModularSummary(craftCode, craftName));
    order.setProductionModules(modules);
    order.setExecutionStages(buildExecutionStages(order, modules));
    order.setCurrentStageName(resolveCurrentStageName(order));
    order.setCurrentStageDeliverable(resolveCurrentStageDeliverable(order, modules));
    return order;
}

private List<CustomWorkflowStage> buildExecutionStages(CustomOrder order, List<String> modules) {
    String status = normalizeCustomOrderStatus(order.getStatus());
    String craftName = firstNonBlank(order.getCategoryName(), "\u5f53\u524d\u6280\u827a");
    List<String> batchCapabilities = buildBatchCapabilities(order.getCategoryCode(), craftName);
    String batchSummary = batchCapabilities.isEmpty() ? "\u8bbe\u8ba1\u8349\u6848" : String.join(" / ", batchCapabilities);
    String moduleChain = modules.isEmpty() ? "\u6682\u65e0\u6a21\u5757\u4fe1\u606f" : String.join(" -> ", modules);

    List<CustomWorkflowStage> stages = new ArrayList<>();
    stages.add(buildWorkflowStage(
            "design",
            "\u667a\u80fd\u8bbe\u8ba1",
            "AI \u8bbe\u8ba1\u5f15\u64ce",
            "\u6839\u636e\u6a21\u677f\u3001\u6587\u5316\u5143\u7d20\u548c\u4e0a\u4f20\u7d20\u6750\u751f\u6210\u5b8b\u97f5\u98ce\u683c\u8349\u56fe\u3002",
            "\u5df2\u751f\u6210 " + batchSummary + " \u7b49\u8bbe\u8ba1\u65b9\u5411\u3002",
            "done"
    ));
    stages.add(buildWorkflowStage(
            "demand",
            "\u9700\u6c42\u5efa\u6863",
            "\u6570\u5b57\u5e73\u53f0",
            "\u5c06\u521b\u610f\u8bf4\u660e\u3001\u7d20\u6750\u3001\u9884\u7b97\u548c\u4ea4\u4ed8\u4fe1\u606f\u6574\u7406\u4e3a\u6b63\u5f0f\u8ba2\u5355\u3002",
            buildDemandDeliverable(order),
            "done"
    ));
    stages.add(buildWorkflowStage(
            "inheritor",
            "\u4f20\u627f\u4eba\u5339\u914d",
            "\u5339\u914d\u5f15\u64ce",
            "\u6309\u6280\u827a\u65b9\u5411\u5339\u914d\u4f20\u627f\u4eba\u5e76\u505a\u6587\u5316\u4e0e\u5de5\u827a\u628a\u5173\u3002",
            buildInheritorDeliverable(order, craftName),
            resolveInheritorStageState(order)
    ));
    stages.add(buildWorkflowStage(
            "artisan",
            "\u5de5\u5320\u6d3e\u5355",
            "\u8c03\u5ea6\u4e2d\u5fc3",
            "\u7ed3\u5408\u6280\u80fd\u6807\u7b7e\u4e0e\u5f53\u524d\u8d1f\u8f7d\u5206\u914d\u5de5\u5320\u3002",
            buildArtisanDeliverable(order, craftName),
            resolveArtisanStageState(order)
    ));
    stages.add(buildWorkflowStage(
            "production",
            "\u6a21\u5757\u5316\u751f\u4ea7",
            "\u4f20\u627f\u4eba + \u5de5\u5320",
            "\u6cbf\u6807\u51c6\u5de5\u827a\u6a21\u5757\u94fe\u8def\u63a8\u8fdb\u5236\u4f5c\u4e0e\u590d\u6838\u3002",
            buildProductionDeliverable(order, moduleChain),
            resolveProductionStageState(status)
    ));
    stages.add(buildWorkflowStage(
            "delivery",
            "\u8d28\u68c0\u4ea4\u4ed8",
            "\u8d28\u68c0 / \u7269\u6d41",
            "\u5b8c\u6210\u8d28\u68c0\u3001\u5305\u88c5\u3001\u53d1\u8d27\u548c\u7b7e\u6536\u95ed\u73af\u3002",
            buildDeliveryDeliverable(status),
            resolveDeliveryStageState(status)
    ));
    return stages;
}

private CustomPlatformCard buildPlatformCard(String title, String summary, String detail) {
    CustomPlatformCard card = new CustomPlatformCard();
    card.setTitle(title);
    card.setSummary(summary);
    card.setDetail(detail);
    return card;
}

private CustomWorkflowStage buildWorkflowStage(String code,
                                               String title,
                                               String owner,
                                               String description,
                                               String deliverable,
                                               String state) {
    CustomWorkflowStage stage = new CustomWorkflowStage();
    stage.setCode(code);
    stage.setTitle(title);
    stage.setOwner(owner);
    stage.setDescription(description);
    stage.setDeliverable(deliverable);
    stage.setState(state);
    return stage;
}

private CustomProductionBlueprint buildProductionBlueprint(String craftCode,
                                                           String craftName,
                                                           String summary,
                                                           List<String> steps,
                                                           String deliverable,
                                                           String trainingValue) {
    CustomProductionBlueprint blueprint = new CustomProductionBlueprint();
    blueprint.setCraftCode(craftCode);
    blueprint.setCraftName(craftName);
    blueprint.setSummary(summary);
    blueprint.setSteps(steps);
    blueprint.setDeliverable(deliverable);
    blueprint.setTrainingValue(trainingValue);
    return blueprint;
}

private String buildAiSummary(String craftCode, String craftName) {
    return switch (normalizeNullable(craftCode) == null ? "" : craftCode.trim().toLowerCase()) {
        case "wind-dispelling" -> "AI\u8d1f\u8d23\u6279\u91cf\u751f\u6210\u793c\u76d2\u7248\u5f0f\u3001\u8336\u5e2d\u63d2\u753b\u4e0e\u8bd7\u53e5\u7eb9\u6837\u65b9\u5411\u3002";
        case "heat-clearing" -> "AI\u8d1f\u8d23\u63d0\u53d6\u6c5d\u74f7\u7684\u91c9\u8272\u3001\u5f00\u7247\u7eb9\u4e0e\u5668\u578b\u6bd4\u4f8b\u65b9\u6848\u3002";
        case "tonic" -> "AI\u8d1f\u8d23\u7ec4\u5408\u94c1\u82b1\u8f68\u8ff9\u3001\u591c\u666f\u8272\u677f\u4e0e\u6d77\u62a5\u6784\u56fe\u63d0\u6848\u3002";
        case "blood-activating" -> "AI\u8d1f\u8d23\u751f\u6210\u95e8\u795e\u7eb9\u6837\u3001\u5409\u8bed\u7248\u5f0f\u4e0e\u8282\u5e86\u63d2\u753b\u8349\u7a3f\u3002";
        default -> "AI\u8d1f\u8d23\u5c06 " + craftName + " \u7684\u7eb9\u6837\u3001\u914d\u8272\u548c\u6784\u56fe\u8f6c\u6210\u53ef\u7b5b\u9009\u7684\u8bbe\u8ba1\u8349\u56fe\u3002";
    };
}

private List<String> buildBatchCapabilities(String craftCode, String craftName) {
    return switch (normalizeNullable(craftCode) == null ? "" : craftCode.trim().toLowerCase()) {
        case "wind-dispelling" -> List.of("\u793c\u76d2\u8349\u56fe", "\u8336\u5e2d\u63d2\u753b", "\u8bd7\u53e5\u7eb9\u6837");
        case "heat-clearing" -> List.of("\u5668\u578b\u8349\u56fe", "\u91c9\u8272\u65b9\u6848", "\u5305\u88c5\u7248\u5f0f");
        case "tonic" -> List.of("\u6d77\u62a5\u8349\u56fe", "\u52a8\u6001\u6784\u56fe", "\u591c\u666f\u914d\u8272");
        case "blood-activating" -> List.of("\u95e8\u795e\u8349\u7a3f", "\u5409\u8bed\u7248\u5f0f", "\u8282\u5e86\u63d2\u753b");
        default -> List.of(craftName + " \u8349\u56fe", craftName + " \u7eb9\u6837", craftName + " \u5305\u88c5\u63d0\u6848");
    };
}

private String buildModularSummary(String craftCode, String craftName) {
    List<String> modules = buildProductionModules(craftCode, craftName);
    return modules.isEmpty() ? "\u5f53\u524d\u5c1a\u672a\u914d\u7f6e\u6a21\u5757\u5316\u751f\u4ea7\u94fe\u8def\u3002" : String.join(" -> ", modules);
}

private List<String> buildProductionModules(String craftCode, String craftName) {
    return switch (normalizeNullable(craftCode) == null ? "" : craftCode.trim().toLowerCase()) {
        case "wind-dispelling" -> List.of("\u793c\u76d2\u7248\u5f0f\u751f\u6210", "\u4f20\u627f\u4eba\u6821\u5ba1", "\u7eb9\u6837\u5b9a\u7a3f", "\u5305\u88c5\u7ed3\u6784\u6253\u6837", "\u624b\u5de5\u88c5\u914d");
        case "heat-clearing" -> List.of("\u5668\u578b\u8349\u56fe\u751f\u6210", "\u5ba1\u6837\u5b9a\u578b", "\u62c9\u576f\u4fee\u576f", "\u4e0a\u91c9\u63a7\u6e29", "\u70e7\u5236\u8d28\u68c0");
        case "tonic" -> List.of("\u94c1\u82b1\u8f68\u8ff9\u751f\u6210", "\u6d77\u62a5\u6784\u56fe\u7b5b\u9009", "\u4f20\u627f\u4eba\u6821\u5ba1", "\u6570\u5b57\u5370\u5237", "\u624b\u5de5\u88c5\u9970");
        case "blood-activating" -> List.of("\u5e95\u7a3f AIGC \u751f\u6210", "\u4f20\u627f\u4eba\u5ba1\u7a3f", "\u624b\u5de5\u523b\u7248", "\u673a\u5668\u5370\u5237", "\u624b\u5de5\u4e0a\u8272");
        default -> List.of(craftName + " \u65b9\u6848\u751f\u6210", "\u4f20\u627f\u4eba\u6821\u5ba1", "\u6807\u51c6\u6a21\u5757\u5236\u4f5c", "\u8d28\u68c0\u4ea4\u4ed8");
    };
}

private String buildDemandDeliverable(CustomOrder order) {
    String title = firstNonBlank(order.getCustomTitle(), order.getTemplateName(), "\u672a\u547d\u540d\u4f5c\u54c1");
    String elements = summarizeText(order.getCulturalElements(), 20);
    return "\u5df2\u56f4\u7ed5\u201c" + title + "\u201d\u5efa\u6863\uff0c\u6587\u5316\u5143\u7d20\uff1a" + firstNonBlank(elements, "\u5f85\u8865\u5145") + "\u3002";
}

private String buildInheritorDeliverable(CustomOrder order, String craftName) {
    if (order.getInheritorName() != null && !order.getInheritorName().isBlank()) {
        return "\u5df2\u5339\u914d\u4f20\u627f\u4eba " + order.getInheritorName() + " \u8d1f\u8d23 " + craftName + " \u6280\u827a\u628a\u5173\u3002";
    }
    return "\u6b63\u5728\u4e3a " + craftName + " \u5339\u914d\u5408\u9002\u7684\u4f20\u627f\u4eba\u3002";
}

private String buildArtisanDeliverable(CustomOrder order, String craftName) {
    if (order.getArtisanName() != null && !order.getArtisanName().isBlank()) {
        return "\u5df2\u5206\u914d\u5de5\u5320 " + order.getArtisanName() + " \u8ddf\u8fdb " + craftName + " \u5236\u4f5c\u4efb\u52a1\u3002";
    }
    return "\u6b63\u5728\u4e3a " + craftName + " \u5b89\u6392\u5de5\u5320\u6d3e\u5de5\u3002";
}

private String buildProductionDeliverable(CustomOrder order, String moduleChain) {
    String status = normalizeCustomOrderStatus(order.getStatus());
    return switch (status) {
        case "DESIGNING" -> "\u5f53\u524d\u8fdb\u5165\u65b9\u6848\u8bbe\u8ba1\u4e0e\u4f20\u627f\u4eba\u6821\u5ba1\u9636\u6bb5\uff0c\u540e\u7eed\u6a21\u5757\u94fe\u8def\uff1a" + moduleChain;
        case "PRODUCING" -> "\u5f53\u524d\u6309\u201c" + moduleChain + "\u201d\u63a8\u8fdb\u6a21\u5757\u5316\u751f\u4ea7\u3002";
        case "QUALITY_CHECK" -> "\u4e3b\u4f53\u5236\u4f5c\u5b8c\u6210\uff0c\u6b63\u5728\u6267\u884c\u8d28\u68c0\u3001\u5305\u88c5\u7b49\u6536\u5c3e\u73af\u8282\u3002";
        case "SHIPPED", "COMPLETED" -> "\u6a21\u5757\u5316\u751f\u4ea7\u5df2\u5b8c\u6210\u6574\u6761\u94fe\u8def\uff1a" + moduleChain;
        case "CANCELLED" -> "\u8ba2\u5355\u5df2\u53d6\u6d88\uff0c\u6a21\u5757\u5316\u751f\u4ea7\u94fe\u8def\u5df2\u505c\u6b62\u3002";
        default -> "\u7cfb\u7edf\u5df2\u51c6\u5907\u4ee5\u4e0b\u6a21\u5757\u5316\u94fe\u8def\uff1a" + moduleChain;
    };
}

private String buildDeliveryDeliverable(String status) {
    return switch (normalizeCustomOrderStatus(status)) {
        case "SHIPPED" -> "\u6210\u54c1\u5df2\u901a\u8fc7\u8d28\u68c0\u5e76\u53d1\u8d27\uff0c\u7b49\u5f85\u7528\u6237\u7b7e\u6536\u3002";
        case "COMPLETED" -> "\u6210\u54c1\u5df2\u7b7e\u6536\u786e\u8ba4\uff0c\u8ba2\u5355\u95ed\u73af\u5b8c\u6210\u3002";
        case "CANCELLED" -> "\u8ba2\u5355\u5df2\u53d6\u6d88\uff0c\u4ea4\u4ed8\u6d41\u7a0b\u672a\u7ee7\u7eed\u6267\u884c\u3002";
        default -> "\u5f85\u751f\u4ea7\u548c\u8d28\u68c0\u5b8c\u6210\u540e\u8fdb\u5165\u4ea4\u4ed8\u3002";
    };
}

private String resolveInheritorStageState(CustomOrder order) {
    String status = normalizeCustomOrderStatus(order.getStatus());
    if (order.getInheritorName() != null && !order.getInheritorName().isBlank()) {
        return "done";
    }
    return "CANCELLED".equals(status) ? "cancelled" : "active";
}

private String resolveArtisanStageState(CustomOrder order) {
    String status = normalizeCustomOrderStatus(order.getStatus());
    if (order.getArtisanName() != null && !order.getArtisanName().isBlank()) {
        return "done";
    }
    if ("CANCELLED".equals(status)) {
        return "cancelled";
    }
    return "SUBMITTED".equals(status) ? "active" : "waiting";
}

private String resolveProductionStageState(String status) {
    return switch (normalizeCustomOrderStatus(status)) {
        case "DESIGNING", "PRODUCING", "QUALITY_CHECK" -> "active";
        case "SHIPPED", "COMPLETED" -> "done";
        case "CANCELLED" -> "cancelled";
        default -> "waiting";
    };
}

private String resolveDeliveryStageState(String status) {
    return switch (normalizeCustomOrderStatus(status)) {
        case "SHIPPED" -> "active";
        case "COMPLETED" -> "done";
        case "CANCELLED" -> "cancelled";
        default -> "waiting";
    };
}

private String resolveCurrentStageName(CustomOrder order) {
    String status = normalizeCustomOrderStatus(order.getStatus());
    return switch (status) {
        case "SUBMITTED" -> "\u9700\u6c42\u5bf9\u63a5\u4e0e\u5339\u914d\u4e2d";
        case "MATCHED" -> "\u5df2\u5b8c\u6210\u5339\u914d\uff0c\u7b49\u5f85\u65b9\u6848\u8bbe\u8ba1";
        case "DESIGNING" -> "AI \u8bbe\u8ba1\u4e0e\u4f20\u627f\u4eba\u6821\u5ba1";
        case "PRODUCING" -> "\u6a21\u5757\u5316\u751f\u4ea7\u8fdb\u884c\u4e2d";
        case "QUALITY_CHECK" -> "\u8d28\u68c0\u4e0e\u5305\u88c5";
        case "SHIPPED" -> "\u6210\u54c1\u8fd0\u8f93\u4e2d";
        case "COMPLETED" -> "\u5b9a\u5236\u8ba2\u5355\u5df2\u5b8c\u6210";
        case "CANCELLED" -> "\u5b9a\u5236\u8ba2\u5355\u5df2\u53d6\u6d88";
        default -> "\u5b9a\u5236\u6d41\u7a0b\u5904\u7406\u4e2d";
    };
}

private String resolveCurrentStageDeliverable(CustomOrder order, List<String> modules) {
    String status = normalizeCustomOrderStatus(order.getStatus());
    String moduleChain = modules.isEmpty() ? "\u6682\u65e0\u6a21\u5757\u4fe1\u606f" : String.join(" -> ", modules);
    return switch (status) {
        case "SUBMITTED", "MATCHED" -> firstNonBlank(order.getMatchingNote(), "\u5e73\u53f0\u6b63\u5728\u4e3a\u8be5\u8ba2\u5355\u5339\u914d\u4eba\u5458\u4e0e\u8d44\u6e90\u3002");
        case "DESIGNING" -> "AI \u6b63\u5728\u56f4\u7ed5\u201c" + firstNonBlank(order.getCustomTitle(), order.getTemplateName(), "\u5f53\u524d\u4f5c\u54c1") + "\u201d\u751f\u6210\u591a\u7248\u8bbe\u8ba1\u65b9\u5411\u3002";
        case "PRODUCING" -> "\u5f53\u524d\u6309\u6a21\u5757\u94fe\u8def\u63a8\u8fdb\uff1a" + moduleChain;
        case "QUALITY_CHECK" -> "\u5f53\u524d\u6b63\u5728\u8fdb\u884c\u8d28\u68c0\u3001\u5305\u88c5\u4e0e\u4ea4\u4ed8\u524d\u590d\u6838\u3002";
        case "SHIPPED" -> "\u6210\u54c1\u5df2\u53d1\u8d27\uff0c\u7b49\u5f85\u6536\u8d27\u786e\u8ba4\u3002";
        case "COMPLETED" -> "\u4ea4\u4ed8\u5df2\u5b8c\u6210\uff0c\u670d\u52a1\u95ed\u73af\u5df2\u5f62\u6210\u3002";
        case "CANCELLED" -> "\u5f53\u524d\u8ba2\u5355\u5df2\u53d6\u6d88\uff0c\u53ef\u91cd\u65b0\u63d0\u4ea4\u65b0\u7684\u5b9a\u5236\u9700\u6c42\u3002";
        default -> "\u8ba2\u5355\u72b6\u6001\u5df2\u66f4\u65b0\u3002";
    };
}

private String summarizeText(String text, int maxLength) {
    String normalized = normalizeNullable(text);
    if (normalized == null) {
        return null;
    }
    if (normalized.length() <= maxLength) {
        return normalized;
    }
    return normalized.substring(0, Math.max(0, maxLength)) + "...";
}

private void applyCustomOrderMatching(CustomOrder order,
                                      CustomProductTemplate template,
                                      TalentProfile inheritor,
                                      TalentProfile artisan) {
    String inheritorName = inheritor == null ? null : displayTalentName(inheritor);
    String artisanName = artisan == null ? null : displayTalentName(artisan);
    order.setInheritorUserId(inheritor == null ? null : inheritor.getUserId());
    order.setInheritorName(inheritorName);
    order.setArtisanUserId(artisan == null ? null : artisan.getUserId());
    order.setArtisanName(artisanName);
    order.setStatus(inheritor != null && artisan != null ? "MATCHED" : "SUBMITTED");
    order.setMatchingNote(buildCustomMatchingNote(template.getCategoryName(), inheritorName, artisanName));
}

private String buildCustomMatchingNote(String categoryName, String inheritorName, String artisanName) {
    String craftName = firstNonBlank(categoryName, "\u5f53\u524d\u6280\u827a");
    if (inheritorName != null && artisanName != null) {
        return "\u7cfb\u7edf\u5df2\u6839\u636e\u201c" + craftName + "\u201d\u5339\u914d\u4f20\u627f\u4eba " + inheritorName + " \u4e0e\u5de5\u5320 " + artisanName + " \u8ddf\u8fdb\u5236\u4f5c\u3002";
    }
    if (inheritorName != null) {
        return "\u7cfb\u7edf\u5df2\u6839\u636e\u201c" + craftName + "\u201d\u5339\u914d\u4f20\u627f\u4eba " + inheritorName + "\uff0c\u5f53\u524d\u7b49\u5f85\u5de5\u5320\u63a5\u5355\u3002";
    }
    if (artisanName != null) {
        return "\u7cfb\u7edf\u5df2\u4e3a " + artisanName + " \u9884\u6392\u4ea7\uff0c\u7b49\u5f85\u4f20\u627f\u4eba\u786e\u8ba4\u65b9\u6848\u3002";
    }
    return "\u5f53\u524d\u6682\u65e0\u53ef\u7528\u4f20\u627f\u4eba\u548c\u5de5\u5320\uff0c\u8ba2\u5355\u5df2\u8fdb\u5165\u4eba\u5de5\u534f\u8c03\u961f\u5217\u3002";
}

private String displayTalentName(TalentProfile profile) {
    if (profile == null) {
        return null;
    }
    return firstNonBlank(profile.getDisplayName(), profile.getUsername(), "\u672a\u547d\u540d\u6210\u5458");
}

    private String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }

    private String normalizeCategoryCode(String code) {
        String normalized = normalizeRequiredText(code, "Category code required");
        return normalized.toLowerCase();
    }

    private int normalizeLimit(Integer limit, int defaultValue, int maxValue) {
        if (limit == null || limit <= 0) {
            return defaultValue;
        }
        return Math.min(limit, maxValue);
    }

    private PageParams normalizePageParams(Integer page, Integer pageSize, int defaultPageSize, int maxPageSize) {
        int safePage = page == null || page <= 0 ? 1 : page;
        int safePageSize = pageSize == null || pageSize <= 0 ? defaultPageSize : Math.min(pageSize, maxPageSize);
        int offset = (safePage - 1) * safePageSize;
        return new PageParams(safePage, safePageSize, offset);
    }

    private <T> AdminPageResult<T> buildAdminPageResult(List<T> items, long total, int page, int pageSize) {
        AdminPageResult<T> result = new AdminPageResult<>();
        result.setItems(items);
        result.setTotal(total);
        result.setPage(page);
        result.setPageSize(pageSize);
        int totalPages = (int) Math.ceil((double) total / pageSize);
        result.setTotalPages(Math.max(totalPages, 1));
        return result;
    }

    private record PageParams(int page, int pageSize, int offset) {
    }
}
