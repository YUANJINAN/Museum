# 软著提交材料打包清单

说明：

- 本清单依据《计算机软件著作权登记办法》整理。
- 截至 `2026-03-28`，中国政府网公布的规则仍要求提交申请表、鉴别材料和相关证明文件。
- 程序鉴别材料通常为源程序前后各连续 `30` 页；文档鉴别材料通常为任一种文档前后各连续 `30` 页。程序每页一般不少于 `50` 行，文档每页一般不少于 `30` 行。

## 一、必须准备的材料

### 1. 软件著作权登记申请表

- 在线填写并导出打印
- 软件名称建议填写：`博物馆文创展示与定制服务系统`
- 版本号建议填写：`V1.0`

### 2. 申请人身份证明

个人申请：

- 身份证复印件

单位申请：

- 营业执照副本复印件
- 法定代表人身份证明材料
- 盖章页

### 3. 源程序鉴别材料

- 建议采用 [COPYRIGHT_SOURCE_DEPOSIT_PLAN.md](e:/JEE/Museum/COPYRIGHT_SOURCE_DEPOSIT_PLAN.md) 中的前后 60 页方案
- 按 A4 纸打印
- 建议保留文件路径、行号、页码

### 4. 文档鉴别材料

建议提交以下文档之一：

- [COPYRIGHT_SOFTWARE_MANUAL_FINAL.md](e:/JEE/Museum/COPYRIGHT_SOFTWARE_MANUAL_FINAL.md)

如需要正式提交，建议转为：

- `.docx`
- `.pdf`

### 5. 相关证明文件

按实际情况提供：

- 著作权归属协议
- 项目任务书
- 合作开发协议
- 原软件授权证明
- 受让或继承证明

如果是独立开发且无合作、继承、受让、改编情形，可不额外提供上述特殊证明。

## 二、建议一并准备的辅助材料

这些一般不是法定必交件，但实际办理时很有用：

- 软件功能截图
- 首页截图
- 登录页截图
- 主要业务模块截图
- 后台管理截图
- 软件说明书封面

## 三、本项目建议打包目录

### 01_申请表

- 软件著作权登记申请表.pdf

### 02_身份证明

- 申请人身份证明.pdf

### 03_源程序

- 源程序前30页.pdf
- 源程序后30页.pdf
- 或合并为：源程序鉴别材料.pdf

### 04_文档

- 软件说明书.pdf

### 05_其他证明

- 著作权归属证明.pdf
- 项目任务书.pdf
- 其他补充证明.pdf

### 06_备份材料

- 系统截图
- 打包说明

## 四、本项目建议纳入交存包的源码范围

- `src/main/java/`
- `src/main/resources/static/`
- `src/main/resources/application.properties`
- `db/create_database.sql`
- `pom.xml`

## 五、本项目建议排除的内容

- `target/`
- `.idea/`
- `.mvn/`
- `scripts/` 中与业务无关的临时脚本
- `HELP.md`
- 所有 `tmp_*`
- 本地缓存、测试报告、编译产物、解包文件

## 六、提交前最终检查

### 1. 名称一致性

- 软件名称
- 简称
- 版本号

### 2. 配置脱敏

确认以下信息未以真实值出现在交存源码中：

- 数据库地址
- 数据库密码
- AI API Key
- 生产环境账号

### 3. 文档一致性

确认申请表、说明书、源码首页名称一致，均使用：

- `博物馆文创展示与定制服务系统 V1.0`

### 4. 交存完整性

确认源程序和文档页数满足要求：

- 程序前后各 30 页
- 文档前后各 30 页，或全文不足 60 页则提交全文

## 七、本项目现成可用文件

- 申请信息最终版： [COPYRIGHT_APPLICATION_FINAL.md](e:/JEE/Museum/COPYRIGHT_APPLICATION_FINAL.md)
- 软件说明书最终版： [COPYRIGHT_SOFTWARE_MANUAL_FINAL.md](e:/JEE/Museum/COPYRIGHT_SOFTWARE_MANUAL_FINAL.md)
- 源码交存建议清单： [COPYRIGHT_SOURCE_DEPOSIT_PLAN.md](e:/JEE/Museum/COPYRIGHT_SOURCE_DEPOSIT_PLAN.md)
- 交存说明： [SOFTCOPYRIGHT_NOTES.md](e:/JEE/Museum/SOFTCOPYRIGHT_NOTES.md)
