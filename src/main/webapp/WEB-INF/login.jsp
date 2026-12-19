<%@ page contentType="text/html;charset=UTF-8" %><%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><title>登录 · 智慧考勤管理系统</title><link rel="stylesheet" href="/static/app.css"><link rel="icon" href="data:,"></head>
<body class="login"><div class="art"><div class="brand"><i>✓</i>智慧考勤管理系统</div>
<div class="slogan"><small>Smart Attendance  /  01</small><h1>每一次到岗，<br>都有清晰记录。</h1><p>打卡、审批与报表，在同一个工作台完成。</p></div>
<div class="dial"><div></div></div><footer>SMART ATTENDANCE MANAGEMENT SYSTEM</footer></div>
<section class="sign"><form id="signin"><small>员工工作台</small><h1>欢迎登录</h1><p>请使用分配的账号登录系统</p>
<label>账号<input name="account" autocomplete="username" placeholder="请输入账号" value="<c:out value='${cookie.remember.value}'/>" required></label>
<label>密码<div class="line"><input name="password" type="password" autocomplete="current-password" placeholder="请输入密码" required><button type="button" onclick="this.previousElementSibling.type=this.previousElementSibling.type=='text'?'password':'text'">显隐</button></div></label>
<label>验证码<div class="line"><input name="code" placeholder="四位数字" required maxlength="4"><img id="captcha" src="/captcha" title="点击刷新" onclick="this.src='/captcha?'+Date.now()"></div></label>
<label class="line"><input type="checkbox" name="remember" ${empty cookie.remember.value?'':'checked'}>记住账号</label><button class="primary">登 录</button><div id="error"></div></form></section>
<script>signin.onsubmit=async e=>{e.preventDefault();let r=await fetch('/login',{method:'POST',headers:{'X-CSRF':'${sessionScope.token}'},body:new FormData(signin)});let j=await r.json();if(j.ok)location.href='/';else{document.querySelector('#error').textContent=j.message;captcha.click();signin.code.value=''}};</script></body></html>
