const NEWS_ACTIVE_TAB_KEY = 'museum_news_active_tab';
const NEWS_ACTIVITY_FILTER_KEY = 'museum_news_activity_filter';
const newsTabSeq = { recommend: 0, latest: 0, activity: 0 };
const ACTIVITY_FILTERS = ['liked', 'favorite', 'published', 'comment', 'follow'];
let newsActivityCache = null;
const ACTIVITY_META = {
    liked: {
        title: '\u6211\u7684\u70B9\u8D5E',
        desc: '\u67E5\u770B\u6700\u8FD1\u70B9\u8D5E\u8FC7\u7684\u793E\u533A\u5185\u5BB9\u3002',
        countKey: 'likedPostCount'
    },
    favorite: {
        title: '\u6211\u7684\u6536\u85CF',
        desc: '\u96C6\u4E2D\u67E5\u770B\u5DF2\u7ECF\u6536\u85CF\u7684\u8D44\u8BAF\u5185\u5BB9\u3002',
        countKey: 'favoritePostCount'
    },
    published: {
        title: '\u6211\u7684\u53D1\u5E03',
        desc: '\u7EDF\u4E00\u67E5\u770B\u4F60\u5728\u793E\u533A\u53D1\u5E03\u8FC7\u7684\u8D44\u8BAF\u5185\u5BB9\u3002',
        countKey: 'publishedPostCount'
    },
    comment: {
        title: '\u6211\u7684\u8BC4\u8BBA',
        desc: '\u6309\u65F6\u95F4\u67E5\u770B\u4F60\u5728\u793E\u533A\u91CC\u7559\u4E0B\u7684\u8BC4\u8BBA\u8BB0\u5F55\u3002',
        countKey: 'commentCount'
    },
    follow: {
        title: '\u6211\u7684\u5173\u6CE8',
        desc: '\u5FEB\u901F\u67E5\u770B\u5DF2\u5173\u6CE8\u4F5C\u8005\u4E0E\u4ED6\u4EEC\u7684\u5185\u5BB9\u89C4\u6A21\u3002',
        countKey: 'followedAuthorCount'
    }
};

function getNewsTypeLabel(type) {
    if (type === 'recommend') return '\u5B8B\u6F6E\u7F8E\u5B66\u7EBF\u4E0B\u6D3B\u52A8\u8D44\u8BAF';
    if (type === 'latest') return '\u5B8B\u97F5\u56DB\u827A\u5C0F\u77E5\u8BC6';
    return '\u793E\u533A\u8D44\u8BAF';
}

function getFollowButtonMarkup(post) {
    const isOwnPost = !!(appState.user && String(appState.user.id) === String(post.authorId || ''));
    if (isOwnPost) return '';
    const active = !!post.followingAuthor;
    return `
        <div class="news-action follow-btn${active ? ' active' : ''}">
            <i>&#x1F441;&#xFE0F;</i> ${active ? '\u5DF2\u5173\u6CE8' : '\u5173\u6CE8\u4F5C\u8005'}
        </div>
    `;
}

function getActivityFilter() {
    const saved = sessionStorage.getItem(NEWS_ACTIVITY_FILTER_KEY);
    return ACTIVITY_FILTERS.includes(saved) ? saved : 'liked';
}

function getActivityPrimaryMeta(data) {
    const metrics = [
        { key: 'liked', label: '\u70B9\u8D5E', count: Number(data.likedPostCount || 0) },
        { key: 'favorite', label: '\u6536\u85CF', count: Number(data.favoritePostCount || 0) },
        { key: 'published', label: '\u53D1\u5E03', count: Number(data.publishedPostCount || 0) },
        { key: 'comment', label: '\u8BC4\u8BBA', count: Number(data.commentCount || 0) },
        { key: 'follow', label: '\u5173\u6CE8', count: Number(data.followedAuthorCount || 0) }
    ];
    let primary = metrics[0];
    metrics.forEach(metric => {
        if (metric.count > primary.count) primary = metric;
    });
    return primary;
}

function pulseActivityGroup(group) {
    if (!group) return;
    group.classList.remove('activity-group-focus');
    void group.offsetWidth;
    group.classList.add('activity-group-focus');
}

function updateActivityStage(filter, data) {
    const meta = ACTIVITY_META[filter] || ACTIVITY_META.liked;
    const titleEl = document.getElementById('news-activity-stage-title');
    const descEl = document.getElementById('news-activity-stage-desc');
    const countEl = document.getElementById('news-activity-stage-count');
    if (titleEl) titleEl.textContent = meta.title;
    if (descEl) descEl.textContent = meta.desc;
    if (countEl) countEl.textContent = String(Number(data && data[meta.countKey] || 0));
}

function markNewsActivityDirty(dirty) {
    const panel = document.getElementById('news-activity-panel');
    if (!panel) return;
    panel.dataset.dirty = dirty ? 'true' : 'false';
}

function getActivityCountsFromSummary() {
    return {
        likedPostCount: Number(document.querySelector('.activity-stat-card[data-target="liked"] strong')?.textContent || 0),
        favoritePostCount: Number(document.querySelector('.activity-stat-card[data-target="favorite"] strong')?.textContent || 0),
        publishedPostCount: Number(document.querySelector('.activity-stat-card[data-target="published"] strong')?.textContent || 0),
        commentCount: Number(document.querySelector('.activity-stat-card[data-target="comment"] strong')?.textContent || 0),
        followedAuthorCount: Number(document.querySelector('.activity-stat-card[data-target="follow"] strong')?.textContent || 0)
    };
}

function setActivityFilter(filter, options) {
    const nextFilter = ACTIVITY_FILTERS.includes(filter) ? filter : 'liked';
    const opts = options || {};
    sessionStorage.setItem(NEWS_ACTIVITY_FILTER_KEY, nextFilter);
    document.querySelectorAll('.activity-filter-chip').forEach(button => {
        button.classList.toggle('active', button.dataset.activityFilter === nextFilter);
    });
    document.querySelectorAll('.activity-stat-card').forEach(card => {
        const active = card.dataset.target === nextFilter;
        card.classList.toggle('active', active);
    });
    if (newsActivityCache) {
        renderActivityStageBody(nextFilter, newsActivityCache);
    }
    const targetGroup = document.getElementById('news-activity-stage');
    if (!targetGroup) return;
    if (opts.pulse !== false) {
        pulseActivityGroup(targetGroup);
    }
    if (opts.scroll) {
        targetGroup.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }
}

function setActivityStageMode(mode) {
    const stage = document.getElementById('news-activity-stage-body');
    if (!stage) return;
    stage.className = 'news-activity-stage-body';
    stage.classList.add(mode === 'posts' ? 'news-activity-posts' : 'news-activity-list');
}

function renderActivityStageBody(filter, data) {
    const stage = document.getElementById('news-activity-stage-body');
    if (!stage) return;
    if (filter === 'liked') {
        setActivityStageMode('posts');
        renderNewsList(stage, data && data.likedPosts ? data.likedPosts : [], '\u6682\u65E0\u70B9\u8D5E\u8BB0\u5F55');
        return;
    }
    if (filter === 'favorite') {
        setActivityStageMode('posts');
        renderNewsList(stage, data && data.favoritePosts ? data.favoritePosts : [], '\u6682\u65E0\u6536\u85CF\u8BB0\u5F55');
        return;
    }
    if (filter === 'published') {
        setActivityStageMode('posts');
        renderNewsList(stage, data && data.publishedPosts ? data.publishedPosts : [], '\u6682\u65E0\u53D1\u5E03\u8D44\u8BAF');
        return;
    }
    if (filter === 'comment') {
        setActivityStageMode('list');
        renderActivityComments(stage, data && data.comments ? data.comments : []);
        return;
    }
    setActivityStageMode('list');
    renderActivityFollows(stage, data && data.followedAuthors ? data.followedAuthors : []);
}

function renderNewsActivityHero(data, loggedIn) {
    const headlineEl = document.getElementById('news-activity-headline');
    const insightEl = document.getElementById('news-activity-insight');
    if (!headlineEl || !insightEl) return;
    if (!loggedIn) {
        headlineEl.textContent = '\u767B\u5F55\u540E\u67E5\u770B\u4F60\u7684\u793E\u533A\u8DB3\u8FF9';
        insightEl.textContent = '\u8FD9\u91CC\u4F1A\u6C47\u603B\u4F60\u7684\u70B9\u8D5E\u3001\u6536\u85CF\u3001\u53D1\u5E03\u3001\u8BC4\u8BBA\u4E0E\u5173\u6CE8\u8BB0\u5F55\uFF0C\u65B9\u4FBF\u7EDF\u4E00\u56DE\u770B\u3002';
        return;
    }
    const displayName = appState.user && (appState.user.displayName || appState.user.username)
        ? (appState.user.displayName || appState.user.username)
        : '\u4F60';
    const total = Number(data.likedPostCount || 0)
        + Number(data.favoritePostCount || 0)
        + Number(data.publishedPostCount || 0)
        + Number(data.commentCount || 0)
        + Number(data.followedAuthorCount || 0);
    if (total <= 0) {
        headlineEl.textContent = `${displayName}\u7684\u4E92\u52A8\u6863\u6848\u8FD8\u662F\u7A7A\u767D`;
        insightEl.textContent = '\u8FD8\u6CA1\u6709\u7559\u4E0B\u4E92\u52A8\u8BB0\u5F55\uFF0C\u53EF\u4EE5\u5148\u53BB\u793E\u533A\u6D4F\u89C8\u8D44\u8BAF\u3001\u8BC4\u8BBA\u6216\u5173\u6CE8\u4F5C\u8005\u3002';
        return;
    }
    const primary = getActivityPrimaryMeta(data);
    headlineEl.textContent = `${displayName}\u7684\u793E\u533A\u4E92\u52A8\u6863\u6848`;
    insightEl.textContent = `\u5F53\u524D\u5171\u7D2F\u8BA1 ${total} \u6761\u4E92\u52A8\u8BB0\u5F55\uFF0C\u5176\u4E2D${primary.label}\u6700\u6D3B\u8DC3\uFF0C\u5DF2\u6709 ${primary.count} \u6761\u3002`;
}

async function loadNewsTab(type) {
    const container = document.getElementById(`news-${type}-container`)
        || document.querySelector(`#${type} .news-container`);
    if (!container) return;
    if (typeof renderLoadingCards === 'function') {
        renderLoadingCards(container, 4, 'news-card');
    } else {
        renderEmpty(container, '加载中...');
    }
    newsTabSeq[type] = (newsTabSeq[type] || 0) + 1;
    const seq = newsTabSeq[type];
    try {
        const posts = await apiRequest(`/news/posts?type=${encodeURIComponent(type)}`);
        if (seq !== newsTabSeq[type]) return;
        renderNewsList(container, posts || []);
    } catch (e) {
        if (seq !== newsTabSeq[type]) return;
        renderEmpty(container, '请求失败，请稍后重试');
    }
}

function openNewsDetailModal(post) {
    const modal = document.getElementById('newsDetailModal');
    if (!modal || !post) return;
    const titleEl = document.getElementById('newsDetailTitle');
    const authorEl = document.getElementById('newsDetailAuthor');
    const dateEl = document.getElementById('newsDetailDate');
    const contentEl = document.getElementById('newsDetailContent');
    if (titleEl) titleEl.textContent = post.title || '\u672A\u547D\u540D\u8D44\u8BAF';
    if (authorEl) authorEl.textContent = post.authorName ? ('\u4F5C\u8005\uFF1A' + post.authorName) : '';
    if (dateEl) {
        const date = formatDate(post.createdAt);
        dateEl.textContent = date ? ('\u66F4\u65B0\u65F6\u95F4\uFF1A' + date) : '';
    }
    if (contentEl) contentEl.textContent = post.content || '\u6682\u65E0\u8BE6\u7EC6\u5185\u5BB9';
    modal.classList.add('active');
}

function bindNewsCardClick(card, post) {
    if (!card) return;
    card.setAttribute('role', 'button');
    card.setAttribute('tabindex', '0');
    card.addEventListener('click', function (e) {
        if (e.target.closest('.news-actions, .news-action, .comment-section, .comment-form, .comment-input, .post-comment')) {
            return;
        }
        openNewsDetailModal(post);
    });
    card.addEventListener('keydown', function (e) {
        if (e.key !== 'Enter' && e.key !== ' ') return;
        if (e.target.closest('.news-actions, .news-action, .comment-section, .comment-form, .comment-input, .post-comment')) {
            return;
        }
        e.preventDefault();
        openNewsDetailModal(post);
    });
}

function renderNewsList(container, posts, emptyMessage) {
    if (!container) return;
    container.innerHTML = '';
    if (!posts || posts.length === 0) {
        renderEmpty(container, emptyMessage || '\u6682\u65E0\u8D44\u8BAF');
        return;
    }
    posts.forEach(post => {
        const card = document.createElement('div');
        card.className = 'news-card';
        card.dataset.newsId = post.id;
        card.dataset.authorId = post.authorId;
        card.dataset.newsType = post.type || '';
        const date = formatDate(post.createdAt);
        card.innerHTML = `
            <div class="news-header">
                <div class="news-title">${escapeHtml(post.title || '')}</div>
                <div class="news-date">${date}</div>
            </div>
            <div class="news-content">${escapeHtml(post.content || '')}</div>
            <div class="news-actions">
                <div class="news-action like-btn${post.likedByCurrentUser ? ' active' : ''}">
                    <i>&#x2764;&#xFE0F;</i> \u70B9\u8D5E <span class="like-count">(${post.likeCount || 0})</span>
                </div>
                <div class="news-action comment-btn">
                    <i>&#x1F4AC;</i> \u8BC4\u8BBA <span class="comment-count">(${post.commentCount || 0})</span>
                </div>
                <div class="news-action favorite-btn${post.favoritedByCurrentUser ? ' active' : ''}">
                    <i>&#x2B50;</i> \u6536\u85CF <span class="favorite-count">(${post.favoriteCount || 0})</span>
                </div>
                ${getFollowButtonMarkup(post)}
            </div>
            <div class="comment-section" data-loaded="false" data-post-id="${post.id}">
                <div class="comment-form">
                    <textarea class="comment-input" placeholder="\u5199\u4E0B\u60A8\u7684\u8BC4\u8BBA..."></textarea>
                    <button class="btn btn-primary post-comment" data-post-id="${post.id}">\u53D1\u5E03\u8BC4\u8BBA</button>
                </div>
                <div class="comments-list"></div>
            </div>
        `;
        bindNewsCardClick(card, post);
        container.appendChild(card);
    });
}

function renderNewsActivitySummary(data) {
    const container = document.getElementById('news-activity-summary');
    if (!container) return;
    const likedCount = Number(data.likedPostCount || 0);
    const favoriteCount = Number(data.favoritePostCount || 0);
    const publishedCount = Number(data.publishedPostCount || 0);
    const commentCount = Number(data.commentCount || 0);
    const followedCount = Number(data.followedAuthorCount || 0);
    container.innerHTML = `
        <div class="activity-stat-card" data-target="liked">
            <div class="activity-stat-icon">&#x2764;&#xFE0F;</div>
            <div class="activity-stat-main">
                <strong>${likedCount}</strong>
                <span>\u70B9\u8D5E\u8BB0\u5F55</span>
            </div>
            <p>\u56DE\u770B\u6700\u8FD1\u8BA4\u53EF\u8FC7\u7684\u5185\u5BB9</p>
        </div>
        <div class="activity-stat-card" data-target="favorite">
            <div class="activity-stat-icon">&#x2B50;</div>
            <div class="activity-stat-main">
                <strong>${favoriteCount}</strong>
                <span>\u6536\u85CF\u8BB0\u5F55</span>
            </div>
            <p>\u96C6\u4E2D\u67E5\u770B\u4F60\u5DF2\u7ECF\u6536\u85CF\u7684\u8D44\u8BAF</p>
        </div>
        <div class="activity-stat-card" data-target="published">
            <div class="activity-stat-icon">&#x270D;&#xFE0F;</div>
            <div class="activity-stat-main">
                <strong>${publishedCount}</strong>
                <span>\u53D1\u5E03\u8D44\u8BAF</span>
            </div>
            <p>\u67E5\u770B\u4F60\u5728\u793E\u533A\u91CC\u53D1\u5E03\u8FC7\u7684\u6240\u6709\u5185\u5BB9</p>
        </div>
        <div class="activity-stat-card" data-target="comment">
            <div class="activity-stat-icon">&#x1F4AC;</div>
            <div class="activity-stat-main">
                <strong>${commentCount}</strong>
                <span>\u8BC4\u8BBA\u8BB0\u5F55</span>
            </div>
            <p>\u5FEB\u901F\u56DE\u770B\u4F60\u5728\u793E\u533A\u91CC\u7559\u4E0B\u7684\u89C2\u70B9</p>
        </div>
        <div class="activity-stat-card" data-target="follow">
            <div class="activity-stat-icon">&#x1F441;&#xFE0F;</div>
            <div class="activity-stat-main">
                <strong>${followedCount}</strong>
                <span>\u5173\u6CE8\u4F5C\u8005</span>
            </div>
            <p>\u7EE7\u7EED\u8DDF\u8FDB\u4F60\u5728\u610F\u7684\u4F5C\u8005\u4E0E\u5185\u5BB9</p>
        </div>
    `;
}

function renderActivityMetaChips(chips) {
    return (chips || [])
        .filter(chip => chip && chip.value)
        .map(chip => `
            <span class="activity-meta-chip">
                <strong>${escapeHtml(chip.label || '')}</strong>
                <span>${escapeHtml(chip.value || '')}</span>
            </span>
        `)
        .join('');
}

function renderActivityComments(container, comments) {
    if (!container) return;
    container.innerHTML = '';
    if (!comments || comments.length === 0) {
        renderEmpty(container, '\u6682\u65E0\u8BC4\u8BBA\u8BB0\u5F55');
        return;
    }
    comments.forEach(comment => {
        const item = document.createElement('article');
        item.className = 'activity-comment-item';
        const title = comment.postTitle || '\u672A\u547D\u540D\u8D44\u8BAF';
        const typeLabel = comment.postType ? getNewsTypeLabel(comment.postType) : '\u793E\u533A\u8BC4\u8BBA';
        const metaChips = [
            { label: '\u4F5C\u8005', value: comment.postAuthorName || '\u672A\u8BBE\u7F6E' },
            { label: '\u5206\u533A', value: typeLabel },
            { label: '\u65F6\u95F4', value: formatDate(comment.createdAt) || '' }
        ];
        item.innerHTML = `
            <div class="activity-entry-shell">
                <div class="activity-entry-mark activity-entry-mark-comment">&#x1F4AC;</div>
                <div class="activity-entry-body">
                    <div class="activity-item-head">
                        <div class="activity-item-title">
                            <strong>${escapeHtml(title)}</strong>
                            <span class="activity-pill">${escapeHtml(typeLabel)}</span>
                        </div>
                    </div>
                    <div class="activity-meta-row">${renderActivityMetaChips(metaChips)}</div>
                    <div class="activity-quote">${escapeHtml(comment.content || '')}</div>
                </div>
            </div>
        `;
        container.appendChild(item);
    });
}

function renderActivityFollows(container, authors) {
    if (!container) return;
    container.innerHTML = '';
    if (!authors || authors.length === 0) {
        renderEmpty(container, '\u6682\u65E0\u5173\u6CE8\u4F5C\u8005');
        return;
    }
    authors.forEach(author => {
        const item = document.createElement('article');
        item.className = 'activity-follow-item';
        const authorName = author.authorName || author.username || '\u672A\u547D\u540D\u4F5C\u8005';
        const avatar = authorName.slice(0, 1).toUpperCase();
        const metaChips = [
            { label: '\u7528\u6237\u540D', value: '@' + (author.username || '-') },
            { label: '\u8D44\u8BAF', value: `${Number(author.postCount || 0)} \u6761` },
            { label: '\u88AB\u5173\u6CE8', value: `${Number(author.followerCount || 0)} \u6B21` }
        ];
        item.innerHTML = `
            <div class="activity-entry-shell">
                <div class="activity-entry-mark activity-entry-mark-follow">&#x1F441;&#xFE0F;</div>
                <div class="activity-entry-body">
                    <div class="activity-item-head">
                        <div class="activity-author">
                            <div class="activity-author-avatar">${escapeHtml(avatar)}</div>
                            <div class="activity-author-copy">
                                <strong>${escapeHtml(authorName)}</strong>
                                <span>${escapeHtml(formatDate(author.followedAt) || '\u65F6\u95F4\u672A\u8BBE\u7F6E')}</span>
                            </div>
                        </div>
                        <span class="activity-pill activity-pill-soft">\u5DF2\u5173\u6CE8</span>
                    </div>
                    <div class="activity-meta-row">${renderActivityMetaChips(metaChips)}</div>
                    <div class="activity-note">\u53EF\u4EE5\u7EE7\u7EED\u5728\u793E\u533A\u91CC\u67E5\u770B\u8BE5\u4F5C\u8005\u7684\u6700\u65B0\u5185\u5BB9\u4E0E\u4E92\u52A8\u52A8\u6001\u3002</div>
                </div>
            </div>
        `;
        container.appendChild(item);
    });
}

function renderNewsActivity(data) {
    newsActivityCache = data || {};
    renderNewsActivityHero(data || {}, !!appState.token);
    renderNewsActivitySummary(data || {});
    renderActivityStageBody(getActivityFilter(), data || {});
    updateActivityStage(getActivityFilter(), data || {});
    setActivityFilter(getActivityFilter(), { pulse: false });
    markNewsActivityDirty(false);
}

function renderNewsActivityLoading() {
    renderNewsActivityHero({}, !!appState.token);
    if (appState.token) {
        const headlineEl = document.getElementById('news-activity-headline');
        const insightEl = document.getElementById('news-activity-insight');
        if (headlineEl) headlineEl.textContent = '\u6B63\u5728\u6574\u7406\u4F60\u7684\u4E92\u52A8\u6863\u6848';
        if (insightEl) insightEl.textContent = '\u7A0D\u7B49\u7247\u523B\uFF0C\u7CFB\u7EDF\u6B63\u5728\u52A0\u8F7D\u70B9\u8D5E\u3001\u6536\u85CF\u3001\u8BC4\u8BBA\u548C\u5173\u6CE8\u8BB0\u5F55\u3002';
    }
    const summary = document.getElementById('news-activity-summary');
    if (summary) {
        summary.innerHTML = `
            <div class="activity-stat-card loading-card"><div class="loading-line loading-line-sm"></div><div class="loading-line"></div></div>
            <div class="activity-stat-card loading-card"><div class="loading-line loading-line-sm"></div><div class="loading-line"></div></div>
            <div class="activity-stat-card loading-card"><div class="loading-line loading-line-sm"></div><div class="loading-line"></div></div>
            <div class="activity-stat-card loading-card"><div class="loading-line loading-line-sm"></div><div class="loading-line"></div></div>
            <div class="activity-stat-card loading-card"><div class="loading-line loading-line-sm"></div><div class="loading-line"></div></div>
        `;
    }
    updateActivityStage(getActivityFilter(), {});
    const stage = document.getElementById('news-activity-stage-body');
    const filter = getActivityFilter();
    if (!stage) return;
    if (filter === 'liked' || filter === 'favorite' || filter === 'published') {
        setActivityStageMode('posts');
        renderLoadingCards(stage, 2, 'news-card');
    } else {
        setActivityStageMode('list');
        renderEmpty(stage, '\u52A0\u8F7D\u4E2D...');
    }
}

async function loadNewsActivity() {
    const activityPanel = document.getElementById('news-activity-panel');
    if (!activityPanel) return;
    if (!appState.token) {
        newsActivityCache = {
            likedPostCount: 0,
            favoritePostCount: 0,
            publishedPostCount: 0,
            commentCount: 0,
            followedAuthorCount: 0,
            likedPosts: [],
            favoritePosts: [],
            publishedPosts: [],
            comments: [],
            followedAuthors: []
        };
        renderNewsActivity({
            likedPostCount: 0,
            favoritePostCount: 0,
            publishedPostCount: 0,
            commentCount: 0,
            followedAuthorCount: 0,
            likedPosts: [],
            favoritePosts: [],
            publishedPosts: [],
            comments: [],
            followedAuthors: []
        });
        setActivityFilter(getActivityFilter(), { pulse: false });
        markNewsActivityDirty(false);
        const stage = document.getElementById('news-activity-stage-body');
        if (stage) {
            renderEmpty(stage, '\u8BF7\u5148\u767B\u5F55\u67E5\u770B\u4E92\u52A8\u8BB0\u5F55');
        }
        return;
    }
    renderNewsActivityLoading();
    newsTabSeq.activity = (newsTabSeq.activity || 0) + 1;
    const seq = newsTabSeq.activity;
    try {
        const data = await apiRequest('/news/me/activity');
        if (seq !== newsTabSeq.activity) return;
        renderNewsActivity(data || {});
    } catch (e) {
        markNewsActivityDirty(true);
        if (seq !== newsTabSeq.activity) return;
        const stage = document.getElementById('news-activity-stage-body');
        if (stage) {
            renderEmpty(stage, '\u52A0\u8F7D\u5931\u8D25');
        }
    }
}

function switchNewsTab(tabId) {
    sessionStorage.setItem(NEWS_ACTIVE_TAB_KEY, tabId);
    document.querySelectorAll('#news-community .tab-btn').forEach(btn => btn.classList.remove('active'));
    const activeBtn = document.querySelector(`#news-community .tab-btn[data-tab="${tabId}"]`);
    if (activeBtn) activeBtn.classList.add('active');
    document.querySelectorAll('#news-community .tab-content').forEach(content => content.classList.remove('active'));
    const target = document.getElementById(tabId);
    if (target) target.classList.add('active');
    if (tabId === 'recommend') {
        loadNewsTab('recommend');
    } else if (tabId === 'latest') {
        loadNewsTab('latest');
    } else if (tabId === 'activity') {
        loadNewsActivity();
    }
}

function setFollowButtonState(button, active) {
    if (!button) return;
    button.classList.toggle('active', !!active);
    button.innerHTML = active
        ? '<i>&#x1F441;&#xFE0F;</i> \u5DF2\u5173\u6CE8'
        : '<i>&#x1F441;&#xFE0F;</i> \u5173\u6CE8\u4F5C\u8005';
}

function syncLikeState(postId, active, count) {
    document.querySelectorAll(`.news-card[data-news-id="${postId}"] .like-btn`).forEach(button => {
        const countEl = button.querySelector('.like-count');
        if (countEl) countEl.textContent = `(${Number(count || 0)})`;
        button.classList.toggle('active', !!active);
    });
}

function syncFavoriteState(postId, active, count) {
    document.querySelectorAll(`.news-card[data-news-id="${postId}"] .favorite-btn`).forEach(button => {
        const countEl = button.querySelector('.favorite-count');
        if (countEl) countEl.textContent = `(${Number(count || 0)})`;
        button.classList.toggle('active', !!active);
    });
}

function syncCommentCount(postId, count) {
    document.querySelectorAll(`.news-card[data-news-id="${postId}"] .comment-count`).forEach(el => {
        el.textContent = `(${Number(count || 0)})`;
    });
}

function syncFollowState(authorId, active) {
    document.querySelectorAll(`.news-card[data-author-id="${authorId}"] .follow-btn`).forEach(button => {
        setFollowButtonState(button, active);
    });
}

async function refreshNewsActivityIfNeeded() {
    const activityTab = document.getElementById('activity');
    if (!activityTab || !appState.token) return;
    if (!activityTab.classList.contains('active')) {
        markNewsActivityDirty(true);
        return;
    }
    await loadNewsActivity();
}

function bindNewsActions() {
    document.addEventListener('click', async function (e) {
        const likeBtn = e.target.closest('.like-btn');
        if (likeBtn) {
            if (!appState.token) { showMessage('\u8bf7\u5148\u767b\u5f55'); return; }
            const card = likeBtn.closest('.news-card');
            const id = card && card.dataset ? card.dataset.newsId : '';
            if (!id) return;
            try {
                likeBtn.style.pointerEvents = 'none';
                const data = await apiRequest(`/news/posts/${id}/like`, { method: 'POST' });
                syncLikeState(id, data.active, data.count);
                await refreshNewsActivityIfNeeded();
            } catch (err) {
                showMessage(err.message);
            } finally {
                likeBtn.style.pointerEvents = '';
            }
            return;
        }

        const favoriteBtn = e.target.closest('.favorite-btn');
        if (favoriteBtn) {
            if (!appState.token) { showMessage('\u8bf7\u5148\u767b\u5f55'); return; }
            const card = favoriteBtn.closest('.news-card');
            const id = card && card.dataset ? card.dataset.newsId : '';
            if (!id) return;
            try {
                favoriteBtn.style.pointerEvents = 'none';
                const data = await apiRequest(`/news/posts/${id}/favorite`, { method: 'POST' });
                syncFavoriteState(id, data.active, data.count);
                await refreshNewsActivityIfNeeded();
            } catch (err) {
                showMessage(err.message);
            } finally {
                favoriteBtn.style.pointerEvents = '';
            }
            return;
        }

        const followBtn = e.target.closest('.follow-btn');
        if (followBtn) {
            if (!appState.token) { showMessage('\u8bf7\u5148\u767b\u5f55'); return; }
            const card = followBtn.closest('.news-card');
            const authorId = card && card.dataset ? card.dataset.authorId : '';
            if (!authorId) return;
            try {
                followBtn.style.pointerEvents = 'none';
                const data = await apiRequest(`/news/users/${authorId}/follow`, { method: 'POST' });
                syncFollowState(authorId, data.active);
                await refreshNewsActivityIfNeeded();
            } catch (err) {
                showMessage(err.message);
            } finally {
                followBtn.style.pointerEvents = '';
            }
            return;
        }

        const commentBtn = e.target.closest('.comment-btn');
        if (commentBtn) {
            const card = commentBtn.closest('.news-card');
            const id = card && card.dataset ? card.dataset.newsId : '';
            const section = card ? card.querySelector('.comment-section') : null;
            if (!section || !id) return;
            if (section.classList.contains('active')) {
                section.classList.remove('active');
                return;
            }
            document.querySelectorAll('.comment-section').forEach(s => s.classList.remove('active'));
            section.classList.add('active');
            if (section.dataset.loaded !== 'true') {
                try {
                    const comments = await apiRequest(`/news/posts/${id}/comments`);
                    renderComments(section, comments || []);
                    section.dataset.loaded = 'true';
                } catch (err) {
                    showMessage(err.message);
                }
            }
            return;
        }

        const postBtn = e.target.closest('.post-comment');
        if (postBtn) {
            if (!appState.token) { showMessage('\u8bf7\u5148\u767b\u5f55'); return; }
            const postId = postBtn.dataset.postId;
            const section = postBtn.closest('.comment-section');
            if (!section || !postId) return;
            const input = section.querySelector('.comment-input');
            const content = input.value.trim();
            if (!content) { showMessage('\u8bf7\u8f93\u5165\u8bc4\u8bba\u5185\u5bb9'); return; }
            try {
                setButtonLoading(postBtn, true, '提交中...');
                const comment = await apiRequest(`/news/posts/${postId}/comments`, {
                    method: 'POST',
                    body: { content }
                });
                prependComment(section, comment);
                const countEl = section.closest('.news-card')?.querySelector('.comment-count');
                const match = countEl ? countEl.textContent.match(/\((\d+)\)/) : null;
                const current = match ? parseInt(match[1], 10) : 0;
                syncCommentCount(postId, current + 1);
                input.value = '';
                await refreshNewsActivityIfNeeded();
            } catch (err) {
                showMessage(err.message);
            } finally {
                setButtonLoading(postBtn, false);
            }
            return;
        }

        const statCard = e.target.closest('.activity-stat-card');
        if (statCard) {
            const target = statCard.dataset.target;
            updateActivityStage(target, getActivityCountsFromSummary());
            setActivityFilter(target, { scroll: false, pulse: true });
            return;
        }

        const filterChip = e.target.closest('.activity-filter-chip');
        if (filterChip) {
            const filter = filterChip.dataset.activityFilter || 'liked';
            updateActivityStage(filter, getActivityCountsFromSummary());
            setActivityFilter(filter, { scroll: false, pulse: true });
            return;
        }
    });
}

function renderComments(section, comments) {
    const list = section.querySelector('.comments-list');
    list.innerHTML = '';
    if (!comments || comments.length === 0) {
        list.innerHTML = '<div style="color:#666;">\u6682\u65e0\u5185\u5bb9</div>';
        return;
    }
    comments.forEach(c => prependComment(section, c, true));
}

function prependComment(section, comment, appendOnly) {
    const list = section.querySelector('.comments-list');
    const item = document.createElement('div');
    item.className = 'comment-item';
    const date = formatDate(comment.createdAt);
    item.innerHTML = `
        <div class="comment-header">
            <span class="comment-author">${escapeHtml(comment.userName || '\u533f\u540d')}</span>
            <span class="comment-date">${date}</span>
        </div>
        <div class="comment-content">${escapeHtml(comment.content || '')}</div>
    `;
    if (appendOnly) {
        list.appendChild(item);
    } else {
        list.insertBefore(item, list.firstChild);
    }
}

function bindNewsPublish() {
    const form = document.getElementById('news-publish-form');
    if (!form) return;

    form.addEventListener('submit', async function (e) {
        e.preventDefault();
        if (!appState.token) { showMessage('\u8bf7\u5148\u767b\u5f55'); return; }
        const title = document.getElementById('news-title').value.trim();
        const content = document.getElementById('news-content').value.trim();
        const tags = document.getElementById('news-tags').value.trim();
        const type = document.getElementById('news-type')?.value || 'latest';
        if (!title || !content) { showMessage('\u8bf7\u586b\u5199\u6807\u9898\u548c\u5185\u5bb9'); return; }
        const submitBtn = document.getElementById('news-submit-btn');
        try {
            setButtonLoading(submitBtn, true, '提交中...');
            await apiRequest('/news/posts', {
                method: 'POST',
                body: { title, content, tags, type }
            });
            form.reset();
            showMessage('\u53d1\u5e03\u6210\u529f');
            await loadNewsTab('recommend');
            await loadNewsTab('latest');
            await refreshNewsActivityIfNeeded();
            switchNewsTab('activity');
        } catch (err) {
            showMessage(err.message);
        } finally {
            setButtonLoading(submitBtn, false);
        }
    });
}

function bindNewsTabs() {
    document.querySelectorAll('#news-community .tab-btn').forEach(button => {
        button.addEventListener('click', function () {
            const tabId = this.getAttribute('data-tab');
            switchNewsTab(tabId);
        });
    });
}

async function initNewsPage() {
    initBase();
    bindNewsActions();
    bindNewsPublish();
    bindNewsTabs();
    await loadNewsTab('recommend');
    await loadNewsTab('latest');
    const savedTab = sessionStorage.getItem(NEWS_ACTIVE_TAB_KEY);
    if (savedTab && ['recommend', 'latest', 'publish', 'activity'].includes(savedTab)) {
        switchNewsTab(savedTab);
    }
}

document.addEventListener('DOMContentLoaded', initNewsPage);

