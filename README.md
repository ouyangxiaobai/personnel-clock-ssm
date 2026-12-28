# 人事管理系统（Spring MVC、Spring、MyBatis）

[99源码网 · 人事管理系统](https://ym.maptoface.com/archives/57968)

系统按管理员、财务和员工三种角色组织人事业务。管理员先维护部门、岗位和员工档案，员工登录后办理考勤和请假，财务人员查看考核信息并处理工资。仓库包含 Web 工程、11 张空表的建表脚本和可独立执行的考勤控制器测试。

## 原系统运行界面

![原系统角色登录页](login.jpg)

**登录与角色选择**　表单向 POST /login 提交，LoginController 根据人员类型选择首页。截图来自历史运行资料，公开版不含原账号，测试账号需按下文初始化。

![原系统管理员工作台](dashboard.jpg)

**管理员工作台**　左侧按人员、组织、薪资和考勤等业务划分菜单。员工档案、岗位和部门分别维护，排查人员信息时可从对应模块进入。

![原系统公告管理列表](notices.jpg)

**公告管理**　管理员可查看公告正文和发布时间，通过列表上方的按钮新增公告。右侧操作列提供编辑和删除入口。

## 请求流程与工程结构

员工登录后，会话中的 type 为 03。访问考勤列表时，ClockController 调用 ClockService 获取列表及当天的记录，再把状态交给 ClockList.jsp。只有员工角色显示打卡按钮。

| 路径 | 职责 |
| --- | --- |
| src/com/mty/cc/controller | 控制器，处理登录、查询与视图选择 |
| src/com/mty/cc/service | 业务接口与实现，考勤入口为 ClockServiceImpl |
| src/com/mty/cc/dao | 数据访问接口与 MyBatis 映射，考勤查询见 ClockDao.xml |
| src/com/mty/cc/po | 数据模型，Clock 保存打卡字段 |
| src/applicationContext.xml、src/springmvc-config.xml | Spring 容器和 MVC 配置 |
| web/WEB-INF/jsp | 角色首页及业务页面 |
| demo/ClockCases.java | 五组独立测试，无需数据库或 Tomcat |

## 独立验证考勤控制器

在仓库根目录使用 JDK 21 和 Maven 3.9，首次构建需要下载依赖。

~~~sh
mvn package org.codehaus.mojo:exec-maven-plugin:3.5.0:java "-Dexec.classpathScope=test" "-Dexec.mainClass=ClockCases"
~~~

demo/ClockCases.java 模拟员工会话、请求和 ClockService，调用原来的 ClockController.findClock。断言检查员工编号、日期条件是否存在、返回视图和状态。五行输出应依次为 01、02、02、03、01。下表按 JSP 条件列出按钮状态，其中 null 和空字符串分别测试。

| 今天查到的记录 | 签退时间 qtime | 状态 | 员工页操作 |
|---|---|---|---|
| 0 条 | 无 | 01 | 上班打卡 |
| 1 条 | null 或空串 | 02 | 下班打卡 |
| 1 条 | 18:00 | 03 | 隐藏两个按钮 |
| 2 条 | 第一条已签退 | 01 | 上班打卡 |

看源码时先区分两次查询。findPageInfo 返回列表，queryFilter 使用员工编号和当天日期决定按钮。MyBatis 取 ptime 前十个字符与日期比较。只有集合长度等于 1 时才读取 qtime。若要支持一天多班，先定义班次和跨日规则，再决定取哪条记录。若每天只允许一班，应把重复记录单列为异常，避免再次提示签到。

## 在隔离环境部署 Web 工程

1. 准备空的 MySQL 5.7 测试实例和 Tomcat 9。工程使用 javax.servlet。构建采用 Maven WAR 插件，源码在 src，视图在 web/WEB-INF/jsp。原项目的本地 jar 已换成 pom.xml 中的依赖，包括 Spring MVC 5.3.39、MyBatis 3.5.16、DBCP2 和 POI 3.11。
2. 在仓库目录启动 mysql 客户端，使用有建库权限的本地测试账户，依次执行下列命令。只在新空库导入一次。

~~~sql
CREATE DATABASE person_demo CHARACTER SET utf8;
USE person_demo;
SOURCE schema.sql;
SHOW TABLES;
INSERT INTO admin (id,username,password,type) VALUES
 ('demoA','demo_admin','LocalA_demo','01'),
 ('demoF','demo_finance','LocalF_demo','02');
INSERT INTO user (id,realname,username,password) VALUES
 ('demo01','演示员工','demo_staff','LocalS_demo');
~~~

3. 确认有 11 张表。单独创建仅可读写该库的数据库用户，将本地连接信息填入 src/db.properties。不要提交真实密码或分享配置后的 WAR。
4. 运行 mvn clean package，将 target/person.war 复制到测试 Tomcat 的 webapps，启动容器后打开 http://localhost:8080/person/gologin 。选择员工并使用上面的 demo_staff 和 LocalS_demo。若修改 WAR 名称，请调整地址中的 person。
5. 从员工考勤列表检查打卡状态。遇到空列表先检查员工编号、服务器日期与 ptime 的日期前缀。若登录页返回 404，检查容器部署日志和上下文路径。出现数据库连接错误时核对端口、库名和本机授权。

## 构建排错

- 若找不到 ClockCases，确认在 pom.xml 所在目录运行命令，并保留 test 类路径设置。
- 若 Maven 编译失败，运行 mvn -version 检查实际使用的 JDK，确认依赖已下载。
- 若员工已签退却再次出现上班打卡按钮，按员工编号和日期检查当天是否存在多条记录。

## 验证范围与许可

已完成 Maven 打包和五组控制器断言。未实际导入 MySQL、启动 Tomcat 或验证登录、工资与导出流程。保留原始教学行为，包括明文密码比较、旧依赖和有限的角色校验。仅限隔离学习环境，勿接入真实员工信息或开放公网。

自有代码按 MIT 授权，见 LICENSE。保留 mty 署名及第三方原声明。jQuery、Layui、X-admin、Excel 工具、字体、图片和 Maven 依赖各自遵循原许可，仓库许可不改变其权利归属。
