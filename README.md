# 人事管理系统 · 从员工打卡看 SSM 的请求流程

[99源码网 · 本项目介绍](https://ym.maptoface.com/archives/57968) ｜ 本仓库免费提供源码、空表结构和复现实验。官网的其他服务单独列出。

员工已经签退，页面怎么又出现了“上班打卡”？顺着登录、查询和 JSP 渲染走一遍，可以看到同一天查不到记录和查出两条记录时，控制器给出了相同的状态码。下方提供无需数据库的实验，也保留了完整 Web 工程。

## 登录和业务入口

![原项目登录页，管理员、财务和员工三个入口](docs/login.jpg)

这是原项目运行截图。公开版没有沿用截图中的账户。管理员维护部门、岗位、员工和招聘信息，财务处理工资，员工查看考勤与请假。登录表单向 POST /login 提交，LoginController 按人员类型选择首页。员工会话中的 type 为 03，ClockList.jsp 只在该角色下显示打卡按钮。

## 先用五组数据验证控制器

在仓库根目录使用 JDK 21 和 Maven 3.9，首次构建需要下载依赖。

~~~sh
mvn package org.codehaus.mojo:exec-maven-plugin:3.5.0:java "-Dexec.classpathScope=test" "-Dexec.mainClass=ClockCases"
~~~

demo/ClockCases.java 模拟员工会话、请求和 ClockService，调用原来的 ClockController.findClock。断言检查员工编号、日期条件是否存在、返回视图和状态。五行输出应依次为 01、02、02、03、01。以下图解取自本次命令输出，按钮文字按 JSP 条件标注。

| 今天查到的记录 | 签退时间 qtime | 状态 | 员工页操作 |
|---|---|---|---|
| 0 条 | 无 | 01 | 上班打卡 |
| 1 条 | null 或空串 | 02 | 下班打卡 |
| 1 条 | 18:00 | 03 | 隐藏两个按钮 |
| 2 条 | 第一条已签退 | 01 | 上班打卡 |

![零条记录](docs/1.png)
![签退字段为 null](docs/2.png)
![空字符串同样等待签退](docs/3.png)
![正常签退](docs/4.png)
![重复记录回到初始状态](docs/5.png)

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

## 验证范围与许可

已完成 Maven 打包和五组控制器断言。未实际导入 MySQL、启动 Tomcat 或验证登录、工资与导出流程。保留原始教学行为，包括明文密码比较、旧依赖和有限的角色校验。仅限隔离学习环境，勿接入真实员工信息或开放公网。

自有代码按 MIT 授权，见 LICENSE。保留 mty 署名及第三方原声明。jQuery、Layui、X-admin、Excel 工具、字体、图片和 Maven 依赖各自遵循原许可，仓库许可不改变其权利归属。
