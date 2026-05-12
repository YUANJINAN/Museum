# 软件著作权交存说明

本项目已整理为适合软著申报的代码版本，当前建议的软件名称为：

`博物馆文创展示与定制服务系统 V1.0`

## 配置说明

源码中不再保留真实数据库密码和 AI Key，运行时请使用环境变量注入：

- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`
- `AI_API_KEY`
- `AI_MODEL`
- `AI_BASE_URL`

## 建议交存范围

建议优先交存以下原创内容：

- `src/main/java/`
- `src/main/resources/static/`
- `src/main/resources/application.properties`
- `db/`
- `pom.xml`

## 建议排除内容

以下内容不建议纳入软著交存包：

- `target/`
- `.idea/`
- `.mvn/`
- `META-INF/`
- `tmp_*`
- `HELP.md`
- 其他编译产物、测试报告、临时脚本和本地调试文件

## 说明书口径建议

系统功能可按以下模块组织说明书：

- 用户注册、登录与资料管理
- 文创产品展示与订单管理
- 文创定制与 AI 辅助生成
- 资讯社区互动
- 知识库与知识图谱
- 后台管理
