# 智慧考勤管理系统

用于本地演示的 Java Web 考勤系统，包含员工打卡、请假与补卡审批、统计和报表导出。技术栈：Spring MVC、MyBatis、MySQL、JSP、Maven。

## 本地运行

1. 安装 JDK 17 或 21、Maven、MySQL 8.4、Tomcat 10.1。用 IntelliJ IDEA 打开 pom.xml，可用 DBeaver 执行 SQL。
2. 将本地 MySQL 配置为监听 127.0.0.1:33319。用数据库管理员按顺序执行 database 目录下的三个 SQL 文件。创建供应用使用的 MySQL 用户 attendance，只授予 smart_attendance 数据库的 SELECT、INSERT、UPDATE、DELETE 权限。通过环境变量 SMART_PASSWORD 把数据库密码传给 Tomcat 进程。
3. 在仓库根目录运行 mvn clean package，生成 target/ROOT.war。
4. 在交互式终端运行 java --class-path target/classes scripts/CreateDemoAdmin.java，自设演示密码。在 DBeaver 执行程序生成的 SQL，创建 demo_admin 登录账号。不要提交生成的 SQL 或密码。
5. 将 ROOT.war 部署到一套专用的本地测试 Tomcat，Connector 仅绑定 127.0.0.1。访问 http://127.0.0.1:8080/（以 Tomcat 实际端口为准），用 demo_admin 登录。

单元测试：mvn test。仓库不包含客户交付包、真实数据、现成账号或预设密码。请勿直接用于生产。
