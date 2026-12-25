# 校园心理服务平台 · SSM 源码与预约实验

**审批时点的是「拒绝」，为什么学生看到「时间冲突」？** 从预约编号 102 出发，追踪状态值在表单、数据库和列表之间的变化。

[99源码网 · 项目介绍](https://ym.maptoface.com/archives/58914) ｜ 本仓库代码可免费获取，官网其他服务另列。

## 先选运行方式

- 动手验证预约逻辑，请运行 AppointmentLab。它用 JDBC 操作本地样例库，从仓库中的 JSP 读取状态文案，生成七份可比较的网页报告。下图均为实验运行截图。
- 阅读原系统，从 WebRoot/index.jsp 转向 e/index.jsp。学生侧有文章、测评、交流和预约，教师侧涉及预约审批，管理员侧包括用户、试题与内容维护。原工程依赖未随库分发的 simple-dev1.01.jar 等组件，**不能用本仓库直接启动完整网站**。实验不加载 Spring，也不执行 JSP 或原控制器。

![四条模拟申请](docs/initial.png)

## 本地安装与运行

已测 Windows、JDK 21、MySQL 5.7.22 和 MySQL Connector/J 5.1.49。建议使用隔离实例，仅绑定回环地址。旧版本仅用于复现。不要导入真实咨询、测评或身份数据。

1. 在仓库根目录打开 MySQL 客户端，使用 utf8 连接。创建全新的空库。已存在同名库时请停止并改用另一隔离实例。schema.sql 只有 24 张表的结构，demo.sql 仅插入四条虚构预约，无账号密码、手机号、咨询内容或测评答案。

~~~sql
CREATE DATABASE appointment_demo CHARACTER SET utf8;
USE appointment_demo;
SOURCE schema.sql
SOURCE demo.sql
SELECT id,hyaccount,fwyid,yydate,state FROM yuyue ORDER BY id;
~~~

2. 在根目录 PowerShell 中准备 JDBC 驱动和编译目录。下面用 Maven 将一个依赖复制到 target。已有驱动也可直接将同名 jar 放进去。

~~~powershell
mvn dependency:copy "-Dartifact=mysql:mysql-connector-java:5.1.49" "-DoutputDirectory=target"
javac -encoding UTF-8 -d target AppointmentLab.java
~~~

3. 使用仅可读取和更新演示库 yuyue 表的本机账号。程序只连接 127.0.0.1，默认端口 3306。示例不含网站登录账号。

~~~powershell
$env:DB_PORT='3306'
$env:DB_USER=Read-Host '演示库用户'
$env:DB_PASSWORD=[Net.NetworkCredential]::new('',(Read-Host '数据库密码' -AsSecureString)).Password
try { java -cp "target;target/mysql-connector-java-5.1.49.jar" AppointmentLab } finally { $env:DB_PASSWORD=$null }

~~~

4. 控制台应依次打印 initial、student、teacher、both、review、result、reset 七个 OK。打开 target 下对应的 HTML 文件，对照下图。程序只在事务中模拟对 101、102 的更新，随后回滚。请保留 InnoDB 表引擎并独占演示库。

## 两张各有三行的清单

在 src/com/daowen/controller/YuyueController.java 的 get 方法里找 hyaccount 和 fwyid。学生 A 的三条记录分属两位导师。导师 7 的三条记录来自两位学生。

![按学生筛选，101、103、104](docs/student.png)

![按导师筛选，101、102、104](docs/teacher.png)

同时匹配两个条件时只剩 101 和 104，它们日期不同。这里检验的是筛选结果，不能据此判断访问权限。

![两条件交集](docs/both.png)

## 同一个数字，两个说法

save 将新预约初始化为 1。WebRoot/admin/yuyuespnext.jsp 提供选项 2 和 3。shenpi 读取 state 后更新预约，缺少该参数时默认值为 3。实验显式给 101 写入 2、给 102 写入 3。

![审批表单的文字映射](docs/review.png)

WebRoot/admin/yuyuesp.jsp 和 WebRoot/e/huiyuan/yuyuemanager.jsp 都把 3 显示成「时间冲突」。表单只说明拒绝，无法证明具体原因。演示保留原文便于对照。若要改进，可将结果和原因分字段存储，并让各页面共用同一份状态表。

![学生和管理列表中的文案](docs/result.png)

![回滚后四条记录都恢复为1](docs/reset.png)

## 常见问题与原工程边界

- No suitable driver 通常说明 jar 名称或路径不匹配。Windows 的类路径分隔符为分号。
- Check JSP wording 表示实验未在三个 JSP 中读到预期标签。请从仓库根目录执行，检查文件编码和页面是否改动。此处用正则匹配现有模板，不能通用解析 JSP。
- unexpected demo rows 时先查询编号和状态，避免重复导入。校验比较编号与状态，其他列供观察。
- 原工程以 src 和 conf 为源码及配置目录，WebRoot 为站点目录，使用 Servlet 3、Spring MVC 4.0、MyBatis 3.4.6、MyBatis-Spring 1.3.2、c3p0 与 PageHelper。需自行取得有使用权的底层框架、标签库和前端插件。conf/db.properties.example 仅供参考，实验不读取该文件。未收录二进制库、上传目录、编辑器和原业务数据。
- 完整网站、登录鉴权、并发预约与自动排班均未验证。旧代码含拼接查询和历史认证逻辑，整理版移除了固定教师初始密码。不得直接用作真实服务。

## 许可

自有代码按 [MIT](LICENSE) 发布。保留原代码署名、AdminLTE、iFadeSlide 等第三方文件的声明。第三方组件适用各自条款，仓库许可不覆盖这些组件。
