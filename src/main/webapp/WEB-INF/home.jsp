<%@ page contentType="text/html;charset=UTF-8" %><%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><meta name="csrf" content="${sessionScope.token}"><title>智慧考勤管理系统</title><link rel="icon" href="data:,"><link rel="stylesheet" href="/webjars/bootstrap/5.3.3/css/bootstrap.min.css"><link rel="stylesheet" href="/static/app.css"></head>
<body><%@include file="nav.jspf"%>
<main id="main">正在读取考勤记录…</main>
<template id="recent"><table><thead><tr><th>姓名</th><th>签到时间</th><th>考勤状态</th></tr></thead><tbody>
<c:forEach items="${recent}" var="r"><tr><td><c:out value="${r.name}"/></td><td>${r.time}</td><td><c:out value="${r.status}"/></td></tr></c:forEach>
<c:if test="${empty recent}"><tr><td colspan="3">今天还没有签到记录</td></tr></c:if></tbody></table></template>
<dialog id="modal"></dialog><div id="toast" hidden></div>
<script src="/webjars/echarts/5.5.1/dist/echarts.min.js"></script><script src="/static/app.js"></script></body></html>
