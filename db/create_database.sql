
DROP DATABASE IF EXISTS museum;
CREATE DATABASE museum CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE museum;

CREATE TABLE users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    email VARCHAR(100),
    phone VARCHAR(30),
    display_name VARCHAR(100),
    role VARCHAR(20) NOT NULL DEFAULT 'USER',
    status TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uq_users_email (email),
    UNIQUE KEY uq_users_phone (phone)
) ENGINE=InnoDB;

CREATE TABLE user_sessions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    token VARCHAR(64) NOT NULL UNIQUE,
    expires_at DATETIME NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_seen_at DATETIME NULL,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

INSERT INTO users (username, password_hash, email, phone, display_name, role, status) VALUES
('system', '$2a$10$wcqtHIoVWCHL96eShwiL../6VRPgUXsPYZOXR6NUn3vEyT9lMQ9Eq', NULL, NULL, '宋韵馆', 'ADMIN', 1);

CREATE TABLE knowledge_categories (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    sort_order INT NOT NULL DEFAULT 0
) ENGINE=InnoDB;

CREATE TABLE knowledge_items (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    category_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    image_url VARCHAR(255),
    description TEXT,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (category_id) REFERENCES knowledge_categories(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE news_posts (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    author_id BIGINT NOT NULL,
    type VARCHAR(30) NOT NULL,
    title VARCHAR(200) NOT NULL,
    content TEXT NOT NULL,
    tags VARCHAR(200),
    like_count INT NOT NULL DEFAULT 0,
    comment_count INT NOT NULL DEFAULT 0,
    favorite_count INT NOT NULL DEFAULT 0,
    status TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (author_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE news_comments (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    post_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    content TEXT NOT NULL,
    status TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (post_id) REFERENCES news_posts(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE post_likes (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    post_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_post_like (post_id, user_id),
    FOREIGN KEY (post_id) REFERENCES news_posts(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE post_favorites (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    post_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_post_favorite (post_id, user_id),
    FOREIGN KEY (post_id) REFERENCES news_posts(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE user_follows (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    follower_id BIGINT NOT NULL,
    followee_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uq_user_follow (follower_id, followee_id),
    FOREIGN KEY (follower_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (followee_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE graph_nodes (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    label VARCHAR(200) NOT NULL,
    node_type VARCHAR(50),
    description TEXT
) ENGINE=InnoDB;

CREATE TABLE graph_edges (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    source_id BIGINT NOT NULL,
    target_id BIGINT NOT NULL,
    relation VARCHAR(100) NOT NULL,
    FOREIGN KEY (source_id) REFERENCES graph_nodes(id) ON DELETE CASCADE,
    FOREIGN KEY (target_id) REFERENCES graph_nodes(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE reports (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    reporter_id BIGINT NULL,
    report_type VARCHAR(50) NOT NULL,
    detail TEXT NOT NULL,
    contact VARCHAR(100),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (reporter_id) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE products (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(200) NOT NULL,
    description TEXT,
    price DECIMAL(10,2) NOT NULL,
    original_price DECIMAL(10,2),
    product_type VARCHAR(50) NOT NULL,
    image_url VARCHAR(255),
    stock INT NOT NULL DEFAULT 0,
    sold INT NOT NULL DEFAULT 0,
    status TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE orders (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_no VARCHAR(32) NOT NULL UNIQUE,
    user_id BIGINT NULL,
    product_id BIGINT NOT NULL,
    product_name VARCHAR(200) NOT NULL,
    price DECIMAL(10,2) NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    receiver_name VARCHAR(100) NOT NULL,
    receiver_phone VARCHAR(30) NOT NULL,
    receiver_address VARCHAR(255) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'CREATED',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL,
    FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE RESTRICT
) ENGINE=InnoDB;

INSERT INTO knowledge_categories (code, name, sort_order) VALUES
('tonic', '打铁花技艺', 1),
('heat-clearing', '汝瓷烧制技艺', 2),
('wind-dispelling', '宋代点茶技艺', 3),
('blood-activating', '木版年画技艺', 4);

INSERT INTO knowledge_items (category_id, title, image_url, description) VALUES
((SELECT id FROM knowledge_categories WHERE code='tonic'), '打铁花起源', './fyimage/dth1.png', '打铁花最早可追溯至南宋时期，与当时的炼铁业的发达和民间信仰有密切关系。在南宋，炼铁业蓬勃发展，铁匠们为了庆祝丰收、祈求平安，便通过将炼铁过程中产生的铁水击打，创造出璀璨的火花效果。是一场历史悠久的民间艺术，也是一场狂野与浪漫交织之下的民间“焰火”。'),
((SELECT id FROM knowledge_categories WHERE code='tonic'), '打铁花工序', './fyimage/dth2.png', '打铁花起源：北宋冶铁工匠的祈福仪式核心工序：① 砌炉→鼓风→1600℃熔铁；② 击板→抛洒→空中炸裂成伞状铁花文化价值：工匠精神象征，兼具驱邪纳吉的节庆功能。'),
((SELECT id FROM knowledge_categories WHERE code='tonic'), '打铁花表演', './fyimage/dth3.png', '打铁花时，打花者头戴反扣着的、起防护作用的葫芦瓢，赤裸上身，一手拿着盛有铁汁的上棒，一手拿着未盛铁汁的下棒，迅速跑至花棚下，用下棒猛击上棒。十几个打花者一棒接一棒，一人跟一人，往来于熔炉和花棚之间，一棒铁花冲天而起，另一棒接踵而至，棒棒相连，络绎不绝，万千星光从天空下散落，承载着千百年文化的传承与浪漫，1600℃的铁水打造出一场视觉盛宴，一道惊险与美妙并存的奇观。'),
((SELECT id FROM knowledge_categories WHERE code='heat-clearing'), '汝瓷审美', './fyimage/rc1.png', '瓷不重彩饰，而以造型、釉色取胜，追求造型美、线条美、古朴美，展现出清丽秀雅的艺术风格。汝窑青瓷的发展与宋人崇尚和自然接近的青色有关，这种审美情趣反映出清逸、无为的思想境界，成为宋代社会的时尚。'),
((SELECT id FROM knowledge_categories WHERE code='heat-clearing'), '汝瓷工艺', './fyimage/rc2.png', '宋代汝瓷起源：北宋中晚期宫廷御窑，窑址河南汝州核心工序：① 选料（高岭土+ 玛瑙）→② 制坯→③ 素烧800℃→④ 玛瑙釉→⑤ 支钉托烧1280℃还原焰文化价值：宋代极简美学的巅峰，体现“天人合一”的哲学思想。'),
((SELECT id FROM knowledge_categories WHERE code='heat-clearing'), '汝瓷天青釉', './fyimage/rc3.png', '汝窑天青釉三足樽承盘 宋 故宫博物院藏宋徽宗赵佶信奉道教，道学崇尚自然含蓄，淡泊质朴的审美观。这一时期的汝窑瓷器正是这种审美情趣的反映，反映出道家清逸、无为的思想境界，成为宋时代上流社会的时尚。'),
((SELECT id FROM knowledge_categories WHERE code='wind-dispelling'), '点茶概述', './fyimage/cd1.png', '茶是中国宋代盛行的茶艺技艺，以精细的步骤和独特的审美闻名。点茶不仅是饮茶方式，更融合了文人雅趣和禅意，宋徽宗《大观茶论》曾详述其要诀。这一技艺深刻影响了日本抹茶道，如今作为传统茶文化的重要组成部分被列入非物质文化遗产，并在现代茶艺复兴中重现光彩。'),
((SELECT id FROM knowledge_categories WHERE code='wind-dispelling'), '点茶七汤', './fyimage/cd2.png', '宋代点茶起源：北宋徽宗《大观茶论》''七汤点茶法'',步骤：炙茶→碾末→罗茶→候汤→熁盏→点茶→斗茶文化价值：文人雅士生活美学的代表，融合禅意与艺术。'),
((SELECT id FROM knowledge_categories WHERE code='wind-dispelling'), '《茶录》点茶', './fyimage/cd3.png', '宋代蔡襄《茶录》记载: ''茶少汤多则云脚散，汤少茶多则粥面聚。钞茶一钱七，先注汤，调令极匀，又添注入，环回去拂，汤上盏可四分则止，视其面色鲜白，着盏无水痕为绝佳。建安开 试，以水痕先者为负，耐久者为胜。'' 亦有云:''茶之佳品，皆点啜之。其煎啜之者，皆常品也。''表明宋代饮茶，时尚的是点茶。'),
((SELECT id FROM knowledge_categories WHERE code='blood-activating'), '木版年画起源', './fyimage/nh1.png', '“千门万户曈曈日，总把新桃换旧符”，中国人自古以来就有用桃符来驱灾辟邪的风俗，一般是用桃木板上书“神荼”、“郁垒”二位尊神的名号，或者用纸划上二神的图像。而到了唐宋时期，则衍生出木版年画这种艺术。'),
((SELECT id FROM knowledge_categories WHERE code='blood-activating'), '木版年画工序', './fyimage/nh2.jpg', '宋代木板年画起源：北宋雕版印刷术分支，杨家埠600 年传承工序：画稿→梨木雕刻→套色印刷→手绘补色→装裱文化价值：承载民间信仰与年俗文化，传递吉祥寓意。'),
((SELECT id FROM knowledge_categories WHERE code='blood-activating'), '木版年画传承', './fyimage/nh2.jpg', '宋代木版年画是中国雕版印刷术与民俗艺术结合的早期典范，以简洁线条和吉祥主题为特色。其技艺依托北宋成熟的雕版技术，题材多为门神、钟馗、吉祥图案等，承载驱邪纳福的民间信仰；朱仙镇等地年画已初具地域风格，采用矿物颜料套印，色彩浓烈质朴，现作为木版年画非遗体系的重要历史源头被保护传承。');

SET @system_id = (SELECT id FROM users WHERE username='system' LIMIT 1);

INSERT INTO news_posts (author_id, type, title, content, tags, like_count, comment_count, favorite_count, status, created_at) VALUES
(@system_id, 'recommend', '跟着宋人逛市集——本周去哪里“穿越”？', '长沙IFS携手长沙市芙蓉区政府以及城市青年艺术平台方实验室，共同打造大宋潮Labs，引燃一场以古鉴今的宋朝摩登美学实验。推开时空大门，穿上汉服与爱人携手共赏千灯盛会，与酒馆明星店小二对辞赢礼品...', '宋潮美学线下活动资讯', 124, 1, 0, 1, '2023-05-15 00:00:00'),
(@system_id, 'recommend', '第二届官窑瓷器烧制技艺大赛邀你来打卡！', '中国（平顶山）第二届官窑瓷器烧制技艺大赛暨中国汝窑“礼赞鹰城”全国陶瓷创意设计大赛作品展暨宝丰县40位省级以上陶瓷大师作品邀请展共展出汝窑陶瓷精品力作210余件（套），涵盖复仿器型、汝瓷文创、紫砂精品等诸多类型，旨在大力弘扬宝丰汝窑文化，让更多人感受汝瓷的瓷韵之美和陶瓷的艺术之美。...', '宋潮美学线下活动资讯', 89, 2, 0, 1, '2023-04-28 00:00:00'),
(@system_id, 'latest', '点茶为什么“七汤”？', '七汤源于蔡襄《茶录》所载分茶仪轨，七次注汤使茶末与水交融渐至乳雾汹涌、咬盏不散。每汤手法各异，逐次调膏、击拂、环注，七遍方显汤色纯白、汤花隽永，故成定式。', '宋韵四艺小知识', 42, 1, 0, 1, '2023-06-02 00:00:00'),
(@system_id, 'latest', '汝瓷为何常用“芝麻挣钉”支烧？', '支钉点细小如芝麻，可减少器底与窑具接触面积，保证釉色“满釉裹足”，同时也留下皇家暗号——五个钉痕。', '宋韵四艺小知识', 37, 1, 0, 1, '2023-05-30 00:00:00'),
(@system_id, 'latest', '年画里的门神为什么一红一绿？', '红色代表“文”赐福，绿色代表“武”驱邪，源自宋代军服配色，一文一武守护家门。', '宋韵四艺小知识', 57, 1, 0, 1, '2023-05-30 00:00:00'),
(@system_id, 'latest', '年画要先印黑色线条，再上彩色，顺序反了会怎样？', '顺序反了会导致色块无轮廓，人物“糊脸”，所以黑色线版永远排在第一版，俗称“母版”。', '宋韵四艺小知识', 63, 1, 0, 1, '2023-03-26 00:00:00'),
(@system_id, 'latest', '铁花为什么一定要 1600 ℃？', '低于 1550 ℃ 铁水黏度高，甩不开；高于 1650 ℃ 则过稀，火星太小，1600 ℃ 刚好“炸”出最亮金雨。', '宋韵四艺小知识', 78, 1, 0, 1, '2023-07-06 00:00:00'),
(@system_id, 'latest', '铁花会烧坏衣服吗？', '不会瞬间烧穿！火星飞行时表面已氧化降温，落到棉布上 0.3 秒即冷却，只留黑点；但化纤面料仍需阻燃服。', '宋韵四艺小知识', 13, 1, 0, 1, '2024-03-26 00:00:00');

INSERT INTO news_comments (post_id, user_id, content, status, created_at) VALUES
((SELECT id FROM news_posts WHERE title='跟着宋人逛市集——本周去哪里“穿越”？' LIMIT 1), @system_id, '这篇文章分析得很到位，期待更多这样的深度分析！', 1, '2023-05-16 00:00:00'),
((SELECT id FROM news_posts WHERE title='第二届官窑瓷器烧制技艺大赛邀你来打卡！' LIMIT 1), @system_id, '+1', 1, '2023-04-30 00:00:00'),
((SELECT id FROM news_posts WHERE title='第二届官窑瓷器烧制技艺大赛邀你来打卡！' LIMIT 1), @system_id, '+2', 1, '2023-04-29 00:00:00'),
((SELECT id FROM news_posts WHERE title='点茶为什么“七汤”？' LIMIT 1), @system_id, '学到了。', 1, '2023-06-03 00:00:00'),
((SELECT id FROM news_posts WHERE title='汝瓷为何常用“芝麻挣钉”支烧？' LIMIT 1), @system_id, '这篇文章很有帮助。', 1, '2023-05-31 00:00:00'),
((SELECT id FROM news_posts WHERE title='年画里的门神为什么一红一绿？' LIMIT 1), @system_id, '666', 1, '2023-05-31 00:00:00'),
((SELECT id FROM news_posts WHERE title='年画要先印黑色线条，再上彩色，顺序反了会怎样？' LIMIT 1), @system_id, '666', 1, '2023-05-31 00:00:00'),
((SELECT id FROM news_posts WHERE title='铁花为什么一定要 1600 ℃？' LIMIT 1), @system_id, '长知识了', 1, '2023-07-07 00:00:00'),
((SELECT id FROM news_posts WHERE title='铁花会烧坏衣服吗？' LIMIT 1), @system_id, '666', 1, '2024-03-27 00:00:00');

UPDATE news_posts p
SET p.comment_count = (
    SELECT COUNT(1)
    FROM news_comments c
    WHERE c.post_id = p.id AND c.status = 1
);

INSERT INTO graph_nodes (label, node_type, description) VALUES
('打铁花', 'craft', '火树银花的表演技艺'),
('汝瓷', 'craft', '北宋御窑青瓷代表'),
('点茶', 'craft', '宋代流行的饮茶方式'),
('木版年画', 'craft', '木版套印年画'),
('打铁花起源', 'topic', '南宋炼铁与民俗祈福'),
('打铁花工序', 'topic', '熔铁击打迸溅成花'),
('打铁花表演', 'topic', '花棚下接力击打成景'),
('汝瓷审美', 'topic', '天青釉与简约之美'),
('汝瓷工艺', 'topic', '选料制坯素烧上釉支钉烧'),
('汝瓷天青釉', 'topic', '宋徽宗时期审美代表'),
('点茶概述', 'topic', '文人雅趣与禅意'),
('点茶七汤', 'topic', '七次注汤成定式'),
('《茶录》点茶', 'topic', '蔡襄记载点茶要诀'),
('木版年画起源', 'topic', '桃符驱邪的演变'),
('木版年画工序', 'topic', '雕版套色与手绘'),
('木版年画传承', 'topic', '门神年画的民俗延续'),
('汴京', 'place', '北宋都城，也是漕运、商贸与城市生活高度集中的核心空间。'),
('临安', 'place', '南宋都城，延续并发展了精致的城市消费与雅集文化。'),
('《清明上河图》', 'culture', '以长卷方式呈现汴京近郊到城内的交通、交易与市井百态。'),
('虹桥漕运', 'topic', '舟船、码头与桥梁共同构成宋代水陆转换的关键场景。'),
('酒肆茶坊', 'place', '宋代城市中常见的社交消费空间，也是点茶与宴饮的重要场所。'),
('瓦舍勾栏', 'culture', '杂剧、说唱、百戏等活动集中展开的城市娱乐空间。'),
('市井百业', 'culture', '商贩、脚夫、船工、店家与手工业者共同构成繁密分工网络。'),
('宋式雅集', 'culture', '焚香、点茶、挂画、插花等活动组合出的文人社交场景。'),
('文人审美', 'culture', '崇尚含蓄、简静与自然趣味，影响器物、空间与社交礼法。'),
('节序游赏', 'culture', '节庆、夜游、赏花和市集活动共同塑造了城市公共生活节奏。'),
('赵佶', 'people', '北宋徽宗，推动点茶、绘画与器物审美在宫廷和士人间传播。'),
('海上贸易', 'culture', '海外交流拓展了宋代瓷器、香药与城市消费的流通半径。');

INSERT INTO graph_nodes (label, node_type, description) VALUES
('御街夜市', 'place', '灯火、食肆与杂卖延续到夜间，体现宋代城市商业的时间延展。'),
('舟楫码头', 'place', '连接漕运、行旅与货物流通的码头空间，是城市经济的重要水路节点。'),
('书肆坊刻', 'culture', '书籍刊刻、图像印制与阅读活动交织，推动了宋代知识与审美传播。'),
('行会作坊', 'culture', '同业组织与手工作坊协同运作，支撑城市生产和定制供给。'),
('蹴鞠百戏', 'culture', '蹴鞠、杂技、说唱与百戏同场出现，体现公共娱乐的高度活跃。'),
('岁时节令', 'culture', '元宵、寒食、端午、中秋等节令串联起城市消费与游赏活动。'),
('西湖游赏', 'place', '临安以西湖为核心的游赏空间，兼具舟游、宴饮与诗会功能。'),
('香事焚香', 'culture', '焚香、试香与香席陈设构成宋人日常雅趣与礼仪实践。'),
('插花清供', 'culture', '折枝花木、瓶器与案头陈设组成清雅的室内观赏体系。'),
('文房器玩', 'culture', '砚屏、笔山、茶具与小型陈设共同塑造案头生活美学。'),
('香药贸易', 'topic', '香料、药材与外来物产的流通网络，连接港口、商路与都市消费。'),
('宋代饮食', 'culture', '面食、羹汤、果子与时令小食构成丰富的城市日常饮食景观。');

INSERT INTO graph_edges (source_id, target_id, relation) VALUES
((SELECT id FROM graph_nodes WHERE label='打铁花'), (SELECT id FROM graph_nodes WHERE label='打铁花起源'), '包含'),
((SELECT id FROM graph_nodes WHERE label='打铁花'), (SELECT id FROM graph_nodes WHERE label='打铁花工序'), '包含'),
((SELECT id FROM graph_nodes WHERE label='打铁花'), (SELECT id FROM graph_nodes WHERE label='打铁花表演'), '包含'),
((SELECT id FROM graph_nodes WHERE label='汝瓷'), (SELECT id FROM graph_nodes WHERE label='汝瓷审美'), '包含'),
((SELECT id FROM graph_nodes WHERE label='汝瓷'), (SELECT id FROM graph_nodes WHERE label='汝瓷工艺'), '包含'),
((SELECT id FROM graph_nodes WHERE label='汝瓷'), (SELECT id FROM graph_nodes WHERE label='汝瓷天青釉'), '包含'),
((SELECT id FROM graph_nodes WHERE label='点茶'), (SELECT id FROM graph_nodes WHERE label='点茶概述'), '包含'),
((SELECT id FROM graph_nodes WHERE label='点茶'), (SELECT id FROM graph_nodes WHERE label='点茶七汤'), '包含'),
((SELECT id FROM graph_nodes WHERE label='点茶'), (SELECT id FROM graph_nodes WHERE label='《茶录》点茶'), '包含'),
((SELECT id FROM graph_nodes WHERE label='木版年画'), (SELECT id FROM graph_nodes WHERE label='木版年画起源'), '包含'),
((SELECT id FROM graph_nodes WHERE label='木版年画'), (SELECT id FROM graph_nodes WHERE label='木版年画工序'), '包含'),
((SELECT id FROM graph_nodes WHERE label='木版年画'), (SELECT id FROM graph_nodes WHERE label='木版年画传承'), '包含'),
((SELECT id FROM graph_nodes WHERE label='打铁花'), (SELECT id FROM graph_nodes WHERE label='点茶'), '同源文化'),
((SELECT id FROM graph_nodes WHERE label='点茶'), (SELECT id FROM graph_nodes WHERE label='汝瓷'), '宋代审美'),
((SELECT id FROM graph_nodes WHERE label='汝瓷'), (SELECT id FROM graph_nodes WHERE label='木版年画'), '民俗传承'),
((SELECT id FROM graph_nodes WHERE label='《清明上河图》'), (SELECT id FROM graph_nodes WHERE label='汴京'), '记录'),
((SELECT id FROM graph_nodes WHERE label='《清明上河图》'), (SELECT id FROM graph_nodes WHERE label='虹桥漕运'), '呈现'),
((SELECT id FROM graph_nodes WHERE label='《清明上河图》'), (SELECT id FROM graph_nodes WHERE label='市井百业'), '描绘'),
((SELECT id FROM graph_nodes WHERE label='汴京'), (SELECT id FROM graph_nodes WHERE label='酒肆茶坊'), '汇聚'),
((SELECT id FROM graph_nodes WHERE label='汴京'), (SELECT id FROM graph_nodes WHERE label='瓦舍勾栏'), '孕育'),
((SELECT id FROM graph_nodes WHERE label='汴京'), (SELECT id FROM graph_nodes WHERE label='市井百业'), '支撑'),
((SELECT id FROM graph_nodes WHERE label='临安'), (SELECT id FROM graph_nodes WHERE label='宋式雅集'), '延续'),
((SELECT id FROM graph_nodes WHERE label='虹桥漕运'), (SELECT id FROM graph_nodes WHERE label='市井百业'), '带动'),
((SELECT id FROM graph_nodes WHERE label='酒肆茶坊'), (SELECT id FROM graph_nodes WHERE label='点茶'), '承载'),
((SELECT id FROM graph_nodes WHERE label='瓦舍勾栏'), (SELECT id FROM graph_nodes WHERE label='节序游赏'), '活跃于'),
((SELECT id FROM graph_nodes WHERE label='点茶'), (SELECT id FROM graph_nodes WHERE label='宋式雅集'), '融入'),
((SELECT id FROM graph_nodes WHERE label='汝瓷'), (SELECT id FROM graph_nodes WHERE label='文人审美'), '体现'),
((SELECT id FROM graph_nodes WHERE label='木版年画'), (SELECT id FROM graph_nodes WHERE label='节序游赏'), '服务于'),
((SELECT id FROM graph_nodes WHERE label='打铁花'), (SELECT id FROM graph_nodes WHERE label='节序游赏'), '烘托'),
((SELECT id FROM graph_nodes WHERE label='赵佶'), (SELECT id FROM graph_nodes WHERE label='点茶'), '推动'),
((SELECT id FROM graph_nodes WHERE label='赵佶'), (SELECT id FROM graph_nodes WHERE label='汝瓷'), '影响'),
((SELECT id FROM graph_nodes WHERE label='宋式雅集'), (SELECT id FROM graph_nodes WHERE label='文人审美'), '体现'),
((SELECT id FROM graph_nodes WHERE label='海上贸易'), (SELECT id FROM graph_nodes WHERE label='汝瓷'), '传播'),
((SELECT id FROM graph_nodes WHERE label='海上贸易'), (SELECT id FROM graph_nodes WHERE label='市井百业'), '扩展'),
((SELECT id FROM graph_nodes WHERE label='酒肆茶坊'), (SELECT id FROM graph_nodes WHERE label='市井百业'), '嵌入');

INSERT INTO graph_edges (source_id, target_id, relation) VALUES
((SELECT id FROM graph_nodes WHERE label='汴京'), (SELECT id FROM graph_nodes WHERE label='御街夜市'), '延展'),
((SELECT id FROM graph_nodes WHERE label='汴京'), (SELECT id FROM graph_nodes WHERE label='舟楫码头'), '联通'),
((SELECT id FROM graph_nodes WHERE label='虹桥漕运'), (SELECT id FROM graph_nodes WHERE label='舟楫码头'), '汇入'),
((SELECT id FROM graph_nodes WHERE label='御街夜市'), (SELECT id FROM graph_nodes WHERE label='宋代饮食'), '汇聚'),
((SELECT id FROM graph_nodes WHERE label='酒肆茶坊'), (SELECT id FROM graph_nodes WHERE label='宋代饮食'), '呈现'),
((SELECT id FROM graph_nodes WHERE label='市井百业'), (SELECT id FROM graph_nodes WHERE label='行会作坊'), '组织'),
((SELECT id FROM graph_nodes WHERE label='市井百业'), (SELECT id FROM graph_nodes WHERE label='书肆坊刻'), '细分'),
((SELECT id FROM graph_nodes WHERE label='瓦舍勾栏'), (SELECT id FROM graph_nodes WHERE label='蹴鞠百戏'), '汇演'),
((SELECT id FROM graph_nodes WHERE label='节序游赏'), (SELECT id FROM graph_nodes WHERE label='岁时节令'), '围绕'),
((SELECT id FROM graph_nodes WHERE label='临安'), (SELECT id FROM graph_nodes WHERE label='西湖游赏'), '展开'),
((SELECT id FROM graph_nodes WHERE label='西湖游赏'), (SELECT id FROM graph_nodes WHERE label='节序游赏'), '融入'),
((SELECT id FROM graph_nodes WHERE label='宋式雅集'), (SELECT id FROM graph_nodes WHERE label='香事焚香'), '包含'),
((SELECT id FROM graph_nodes WHERE label='宋式雅集'), (SELECT id FROM graph_nodes WHERE label='插花清供'), '包含'),
((SELECT id FROM graph_nodes WHERE label='宋式雅集'), (SELECT id FROM graph_nodes WHERE label='文房器玩'), '陈设'),
((SELECT id FROM graph_nodes WHERE label='文人审美'), (SELECT id FROM graph_nodes WHERE label='香事焚香'), '规约'),
((SELECT id FROM graph_nodes WHERE label='文人审美'), (SELECT id FROM graph_nodes WHERE label='插花清供'), '润饰'),
((SELECT id FROM graph_nodes WHERE label='文人审美'), (SELECT id FROM graph_nodes WHERE label='文房器玩'), '影响'),
((SELECT id FROM graph_nodes WHERE label='海上贸易'), (SELECT id FROM graph_nodes WHERE label='香药贸易'), '推动'),
((SELECT id FROM graph_nodes WHERE label='香药贸易'), (SELECT id FROM graph_nodes WHERE label='香事焚香'), '供给'),
((SELECT id FROM graph_nodes WHERE label='海上贸易'), (SELECT id FROM graph_nodes WHERE label='宋代饮食'), '丰富'),
((SELECT id FROM graph_nodes WHERE label='书肆坊刻'), (SELECT id FROM graph_nodes WHERE label='木版年画'), '共享版刻'),
((SELECT id FROM graph_nodes WHERE label='书肆坊刻'), (SELECT id FROM graph_nodes WHERE label='文房器玩'), '丰富'),
((SELECT id FROM graph_nodes WHERE label='西湖游赏'), (SELECT id FROM graph_nodes WHERE label='酒肆茶坊'), '牵动'),
((SELECT id FROM graph_nodes WHERE label='御街夜市'), (SELECT id FROM graph_nodes WHERE label='瓦舍勾栏'), '带动');

INSERT INTO products (name, description, price, original_price, product_type, image_url, stock, sold) VALUES
('“宋韵点茶”海报', '清风拂盏，点出千年风雅韵！茶烟袅袅，齿颊留香梦回宋！', 20.00, NULL, 'derivative', './fyimage/cp1.jpg', 200, 0),
('“门神木版年画”海报', '朱砂拓祥瑞，刀笔刻春秋！一纸门神在，万家福运守！', 20.00, NULL, 'derivative', './fyimage/cp2.jpg', 200, 0),
('“匠人打铁花”海报', '雨过天青云破处，千年窑火淬天青！素胚浴火凝玉魂，开片惊鸿照影来！', 20.00, NULL, 'derivative', './fyimage/cp3.jpg', 200, 0),
('“宋韵汝瓷”海报', '捧一抹千年天青，品一盏雨过云破。汝窑雅韵，咖啡留香', 35.00, NULL, 'derivative', './fyimage/cp4.jpg', 200, 0),
('“宋韵汝瓷”咖啡罐', '火树银花凝于罐，匠心浓香醒神魄。非遗活力，咖香四溢。', 35.00, NULL, 'derivative', './fyimage/cp5.jpg', 200, 0),
('“宋韵铁花”咖啡罐', '火树银花凝于罐，匠心浓香醒神魄。非遗活力，咖香四溢。', 35.00, NULL, 'derivative', './fyimage/cp6.jpg', 200, 0),
('“宋韵点茶”咖啡罐', '点茶意趣融咖香，雪沫乳花唤宋韵。一盏清欢，齿颊生芳。', 35.00, NULL, 'derivative', './fyimage/cp7.jpg', 200, 0),
('“宋韵四艺”日历', '铁树银花落星辰，火雨璀璨耀夜空！赤膊匠心舞乾坤，惊险壮美叹非遗！', 20.00, NULL, 'derivative', './fyimage/cp8.jpg', 200, 0),
('“宋韵铁花点茶”咖啡杯套装', '宋韵双绝，一壶承欢：铁花映豪情，点茶品幽然。让每一次举杯，都是非遗盛宴。', 40.00, NULL, 'derivative', './fyimage/cp9.jpg', 200, 0),
('“宋韵木板年画”文化时尚袋', '“朱门祥瑞肩上挎，纳福守安载满归！”年画门神守护你的包包！能装耐造颜值高，买菜逛街背出去，回头率爆表，福气满满！', 50.00, NULL, 'derivative', './fyimage/cp10.jpg', 200, 0),
('“宋韵打铁花”文化时尚袋', '“火树银花掌中绽，百炼千锤承万重！”背上它，自带“铁花”BGM！非遗潮包，结实抗造，逛街买菜通勤全能扛！', 50.00, NULL, 'derivative', './fyimage/cp11.jpg', 200, 0),
('“宋韵点茶”文化时尚袋', '“雪沫乳花盈一袋，清风宋韵随身行！”“把‘雪沫乳花’挎肩上！轻巧能装还环保，通勤、逛街、逛展，有文化又有品！', 50.00, NULL, 'derivative', './fyimage/cp12.jpg', 200, 0),
('“宋韵汝瓷”文化时尚袋', '“天青过雨凝素袋，承珍纳雅自生辉”“把‘天青色等烟雨’背回家！简约不简单，环保又耐用，装书、装电脑、装礼物，特有面子！', 50.00, NULL, 'derivative', './fyimage/cp13.jpg', 200, 0),
('“宋韵四艺”邮票套餐', '“一票一非遗，四艺全收藏！打铁花的璀璨、点茶的雅致、门神的吉祥、汝瓷的绝色——全部浓缩在这套邮票里！', 30.00, NULL, 'derivative', './fyimage/cp14.jpg', 200, 0),
('“宋韵点茶”扇子', '“宋韵点茶”扇子将宋代点茶的风雅与夏日清凉巧妙结合，是手持式非遗艺术品。文案需突出“扇面点茶”的意境美、实用功能、便携雅趣，同时兼顾工艺细节。', 15.00, NULL, 'derivative', './fyimage/cp15.png', 200, 0),
('“宋韵汝瓷”剪纸元素茶壶', '“雨过天青云破处，一壶承尽宋时春。自用显品味，送人够分量，一把壶用三代，茶席颜值担当！', 60.00, NULL, 'derivative', './fyimage/cp16.png', 200, 0),
('“宋韵汝瓷”剪纸元素茶杯', '“宋韵汝瓷”剪纸元素茶杯巧妙融合汝瓷制造工艺与剪纸镂空技艺，是“光影与釉色的双重非遗艺术”。配手工桐木礼盒！送茶友被夸懂行，送闺蜜小众不撞款！', 40.00, NULL, 'derivative', './fyimage/cp17.png', 200, 0),
('“宋韵四艺”勋章套餐', '“宋韵四艺”勋章是将打铁花、点茶、门神年画、汝瓷烧制四大非遗技艺浓缩为微型胸针，主打“佩戴式文化符号”。防氧化金属+低温珐琅，久戴不褪色，传家小物从胸针开始！', 40.00, NULL, 'derivative', './fyimage/cp18.jpg', 200, 0),
('“宋韵四艺”文创扇', '“宋韵四艺”文创扇将打铁花、点茶、门神年画、汝瓷烧制四大非遗浓缩于方寸扇面，是“执扇观四艺，摇风纳乾坤”的行走式文化展。非遗文创扇，自用显品味，送人镇场面，配礼盒证书，夏日文化礼TOP1！', 35.00, NULL, 'derivative', './fyimage/cp19.png', 200, 0),
('长白山人参', '优质长白山人参，大补元气，复脉固脱，补脾益肺', 980.00, 1200.00, 'flash_sale', './fyimage/cp15.png', 1, 4),
('安神助眠枕', '内含薰衣草、菊花等安神助眠中药材，改善睡眠质量', 158.00, 198.00, 'flash_sale', './fyimage/cp16.png', 3, 7),
('清热降火茶', '内含金银花、菊花等清热中药材，适合上火人群', 48.00, 68.00, 'flash_sale', './fyimage/cp17.png', 5, 10),
('薰衣草精油', '提取自优质薰衣草，舒缓神经，改善睡眠', 98.00, 128.00, 'flash_sale', './fyimage/cp18.jpg', 1, 9),
('内蒙古黄芪', '补气固表，利尿托毒，排脓，敛疮生肌', 220.00, 280.00, 'flash_sale', './fyimage/cp19.png', 1, 9),
('舒筋活络浴包', '内含红花、艾叶等活血中药材，缓解疲劳', 45.00, 58.00, 'flash_sale', './fyimage/cp1.jpg', 5, 15);

CREATE TABLE cultural_templates (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(120) NOT NULL,
    craft_type VARCHAR(50) NOT NULL,
    preview_image VARCHAR(255),
    base_description TEXT,
    reference_materials TEXT,
    base_price DECIMAL(10,2) NOT NULL DEFAULT 0,
    est_days INT NOT NULL DEFAULT 7,
    status TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE heritage_inheritors (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    craft_type VARCHAR(50) NOT NULL,
    level VARCHAR(30),
    profile TEXT,
    contact VARCHAR(100),
    active_orders INT NOT NULL DEFAULT 0,
    status TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE heritage_craftsmen (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    inheritor_id BIGINT NULL,
    name VARCHAR(100) NOT NULL,
    craft_type VARCHAR(50) NOT NULL,
    skill_tag VARCHAR(120),
    capacity INT NOT NULL DEFAULT 3,
    active_orders INT NOT NULL DEFAULT 0,
    status TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (inheritor_id) REFERENCES heritage_inheritors(id) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE customization_orders (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_no VARCHAR(32) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    template_id BIGINT NOT NULL,
    template_name VARCHAR(200) NOT NULL,
    craft_type VARCHAR(50) NOT NULL,
    order_title VARCHAR(200) NOT NULL,
    style_text TEXT,
    material_payload TEXT,
    cultural_elements TEXT,
    asset_description TEXT,
    color_scheme VARCHAR(120),
    size_note VARCHAR(255),
    budget_price DECIMAL(10,2),
    estimated_price DECIMAL(10,2),
    quantity INT NOT NULL DEFAULT 1,
    receiver_name VARCHAR(100) NOT NULL,
    receiver_phone VARCHAR(30) NOT NULL,
    receiver_address VARCHAR(255) NOT NULL,
    ai_title_suggestion VARCHAR(200),
    ai_selling_copy TEXT,
    ai_design_prompt TEXT,
    ai_craft_prompt TEXT,
    ai_packaging_suggestion TEXT,
    ai_keywords TEXT,
    ai_model VARCHAR(80),
    ai_request_id VARCHAR(120),
    ai_image_prompt TEXT,
    ai_image_revised_prompt TEXT,
    ai_image_data MEDIUMTEXT,
    ai_image_model VARCHAR(80),
    ai_image_request_id VARCHAR(120),
    expected_date DATE NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
    inheritor_id BIGINT NULL,
    craftsman_id BIGINT NULL,
    admin_note VARCHAR(255),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (template_id) REFERENCES cultural_templates(id) ON DELETE RESTRICT,
    FOREIGN KEY (inheritor_id) REFERENCES heritage_inheritors(id) ON DELETE SET NULL,
    FOREIGN KEY (craftsman_id) REFERENCES heritage_craftsmen(id) ON DELETE SET NULL
) ENGINE=InnoDB;

INSERT INTO cultural_templates (name, craft_type, preview_image, base_description, reference_materials, base_price, est_days, status) VALUES
('宋韵点茶礼盒', 'wind-dispelling', './fyimage/cp7.jpg', '以宋代点茶器型和纹样为核心，适合定制礼盒、纪念套装。', '茶盏纹样、点茶诗句、节气主题图', 168.00, 10, 1),
('汝瓷器型文创', 'heat-clearing', './fyimage/cp16.png', '以汝瓷天青色和经典器型为灵感，适配杯具、摆件定制。', '天青釉色板、汝瓷开片纹、器型草图', 238.00, 15, 1),
('打铁花夜景海报', 'tonic', './fyimage/cp3.jpg', '融合打铁花动态火花元素，适配海报、挂画、包装设计。', '铁花动作瞬间、夜景色板、火花轨迹', 99.00, 7, 1),
('木版年画节庆套装', 'blood-activating', './fyimage/cp10.jpg', '结合门神与吉祥纹样，适配节庆礼盒和文旅伴手礼。', '门神版画、吉语题字、节庆配色', 188.00, 12, 1);

INSERT INTO heritage_inheritors (name, craft_type, level, profile, contact, active_orders, status) VALUES
('李传承', 'wind-dispelling', '国家级', '宋代点茶非遗传承人，擅长礼茶设计与文化转译。', '18800010001', 0, 1),
('周传承', 'heat-clearing', '省级', '汝瓷烧制技艺传承人，擅长器型创新与釉色复原。', '18800010002', 0, 1),
('王传承', 'tonic', '省级', '打铁花技艺传承人，擅长舞台视觉与文创转化。', '18800010003', 0, 1),
('赵传承', 'blood-activating', '市级', '木版年画传承人，擅长版画叙事与衍生设计。', '18800010004', 0, 1);

INSERT INTO heritage_craftsmen (inheritor_id, name, craft_type, skill_tag, capacity, active_orders, status) VALUES
((SELECT id FROM heritage_inheritors WHERE name='李传承' LIMIT 1), '点茶工匠A', 'wind-dispelling', '礼盒打样/纹样处理', 4, 0, 1),
((SELECT id FROM heritage_inheritors WHERE name='李传承' LIMIT 1), '点茶工匠B', 'wind-dispelling', '包装结构/手工装配', 3, 0, 1),
((SELECT id FROM heritage_inheritors WHERE name='周传承' LIMIT 1), '汝瓷工匠A', 'heat-clearing', '器型建模/上釉', 3, 0, 1),
((SELECT id FROM heritage_inheritors WHERE name='周传承' LIMIT 1), '汝瓷工匠B', 'heat-clearing', '烧制控温/质检', 2, 0, 1),
((SELECT id FROM heritage_inheritors WHERE name='王传承' LIMIT 1), '铁花工匠A', 'tonic', '视觉设计/动态构图', 4, 0, 1),
((SELECT id FROM heritage_inheritors WHERE name='赵传承' LIMIT 1), '年画工匠A', 'blood-activating', '版样雕刻/套色', 4, 0, 1);
