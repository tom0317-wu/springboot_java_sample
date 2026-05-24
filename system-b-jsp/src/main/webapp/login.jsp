<%--
  login.jsp：登入頁
  - 為何用原生 XMLHttpRequest？教學目的是讓新手了解最底層的 AJAX，
    fetch / jQuery 都是更上層的包裝；理解 XHR 之後再學那些會更踏實。
  - 為何用 JSON 傳遞？前後端都用 JSON 是現在主流（REST 風格），
    Servlet 端可直接用 Jackson 解析。
  - 預設帳密：admin / admin123
--%>
<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-Hant">
<head>
    <meta charset="UTF-8">
    <title>登入 - World Web</title>
    <style>
        body { font-family: sans-serif; padding: 40px; }
        .box { max-width: 320px; padding: 20px; border: 1px solid #ccc; border-radius: 6px; }
        input { width: 100%; padding: 6px; margin: 6px 0; box-sizing: border-box; }
        button { padding: 6px 16px; }
        #msg { color: red; min-height: 1.2em; }
    </style>
</head>
<body>
<div class="box">
    <h2>登入</h2>
    <label>帳號：<input id="username" value="admin"></label>
    <label>密碼：<input id="password" type="password" value="admin123"></label>
    <button id="btnLogin">登入</button>
    <p id="msg"></p>
</div>

<script>
    // 取得 context path，例如 /system-b-jsp
    var CTX = '<%= request.getContextPath() %>';

    document.getElementById('btnLogin').addEventListener('click', function () {
        var username = document.getElementById('username').value;
        var password = document.getElementById('password').value;
        var msg = document.getElementById('msg');
        msg.textContent = '登入中…';

        // === 原生 XMLHttpRequest：學習底層 AJAX ===
        var xhr = new XMLHttpRequest();
        xhr.open('POST', CTX + '/login', true);
        xhr.setRequestHeader('Content-Type', 'application/json');
        xhr.onreadystatechange = function () {
            // readyState === 4 表示請求完成
            if (xhr.readyState !== 4) return;
            try {
                var data = JSON.parse(xhr.responseText);
                if (data.ok) {
                    // 登入成功 → 由 server 告訴我們要跳哪一頁
                    location.href = CTX + '/' + data.redirect;
                } else {
                    msg.textContent = data.message || '登入失敗';
                }
            } catch (e) {
                msg.textContent = '解析回應失敗：' + e.message;
            }
        };
        // 把 JSON 物件序列化成字串送出
        xhr.send(JSON.stringify({ username: username, password: password }));
    });
</script>
</body>
</html>
