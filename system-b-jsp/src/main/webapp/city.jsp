<%--
  city.jsp：城市 CRUD 教學頁
  - 上方顯示登入者與登出連結
  - 透過 AJAX（原生 XMLHttpRequest）呼叫 /city 系列 API
  - 為了教學簡單，編輯與改人口都用 prompt() 取得輸入值
--%>
<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-Hant">
<head>
    <meta charset="UTF-8">
    <title>City 管理 - World Web</title>
    <style>
        body { font-family: sans-serif; padding: 20px; }
        table { border-collapse: collapse; width: 100%; margin-top: 10px; }
        th, td { border: 1px solid #ccc; padding: 6px 10px; text-align: left; }
        th { background: #eee; }
        .toolbar { margin: 10px 0; }
        .toolbar input { padding: 4px; }
        .form { margin-top: 20px; padding: 10px; border: 1px solid #ccc; border-radius: 6px; }
        .form input { padding: 4px; margin: 2px; }
        button { padding: 4px 10px; margin: 0 2px; }
        .topbar { display: flex; justify-content: space-between; align-items: center; }
    </style>
</head>
<body>

<div class="topbar">
    <h2>City 管理</h2>
    <div>
        歡迎，<b><%= session.getAttribute("username") %></b>
        ｜ <a href="<%= request.getContextPath() %>/logout">登出</a>
    </div>
</div>

<div class="toolbar">
    CountryCode：
    <input id="filterCountry" placeholder="例如 USA" maxlength="3">
    <button id="btnSearch">查詢</button>
    <button id="btnReload">全部</button>
</div>

<table>
    <thead>
    <tr>
        <th>ID</th><th>Name</th><th>CountryCode</th><th>District</th><th>Population</th><th>操作</th>
    </tr>
    </thead>
    <tbody id="cityTbody"></tbody>
</table>

<div class="form">
    <h3>新增 City</h3>
    Name: <input id="newName" maxlength="35">
    CountryCode: <input id="newCountry" maxlength="3">
    District: <input id="newDistrict">
    Population: <input id="newPopulation" type="number">
    <button id="btnCreate">新增</button>
</div>

<script>
    var CTX = '<%= request.getContextPath() %>';

    /**
     * 系統 A 統一回傳格式為 {code, message, data}。
     * 前端需要的就是 data；這個 helper 把外層脫掉。
     * 對 DELETE 等無 body 的回應（data 為字串、null、或不是物件）直接原樣回傳。
     */
    function unwrap(payload) {
        if (payload && typeof payload === 'object'
            && Object.prototype.hasOwnProperty.call(payload, 'code')
            && Object.prototype.hasOwnProperty.call(payload, 'data')) {
            return payload.data;
        }
        return payload;
    }

    /**
     * 共用：發送 AJAX，使用原生 XMLHttpRequest
     * @param method  HTTP method
     * @param url     URL（相對或絕對皆可）
     * @param body    object 或 null
     * @param cb      function(status, dataOrText)  — data 已脫去 ApiResponse 外層
     */
    function ajax(method, url, body, cb) {
        var xhr = new XMLHttpRequest();
        xhr.open(method, url, true);
        xhr.setRequestHeader('Content-Type', 'application/json');
        xhr.onreadystatechange = function () {
            if (xhr.readyState !== 4) return;
            var data = xhr.responseText;
            try {
                data = JSON.parse(xhr.responseText);
                data = unwrap(data); // 自動脫去 {code,message,data} 外層
            } catch (e) { /* 204 或空 body 留原樣 */ }
            cb(xhr.status, data);
        };
        xhr.send(body == null ? null : JSON.stringify(body));
    }

    /** 把後端回來的 city 陣列畫到 tbody */
    function render(list) {
        var tbody = document.getElementById('cityTbody');
        tbody.innerHTML = '';
        if (!Array.isArray(list)) {
            tbody.innerHTML = '<tr><td colspan="6">沒有資料或回應格式錯誤</td></tr>';
            return;
        }
        list.forEach(function (c) {
            var tr = document.createElement('tr');
            tr.innerHTML =
                '<td>' + c.id + '</td>' +
                '<td>' + (c.name || '') + '</td>' +
                '<td>' + (c.countryCode || '') + '</td>' +
                '<td>' + (c.district || '') + '</td>' +
                '<td>' + (c.population || 0) + '</td>' +
                '<td>' +
                  '<button onclick="onEdit(' + c.id + ')">修改</button>' +
                  '<button onclick="onPatchPop(' + c.id + ')">改人口</button>' +
                  '<button onclick="onDelete(' + c.id + ')">刪除</button>' +
                '</td>';
            tbody.appendChild(tr);
        });
    }

    /**
     * 重查清單時保留目前查詢框的 CountryCode。
     * 新增 / 修改 / 改人口 / 刪除完成後都用這個，避免「篩選 JPN 後一改完就跳回全部」。
     */
    function reloadKeepFilter() {
        var c = document.getElementById('filterCountry').value.trim();
        loadList(c);
    }

    /** 清空新增表單的四個欄位（新增成功後呼叫） */
    function clearCreateForm() {
        document.getElementById('newName').value = '';
        document.getElementById('newCountry').value = '';
        document.getElementById('newDistrict').value = '';
        document.getElementById('newPopulation').value = '';
    }

    /** 載入清單 */
    function loadList(country) {
        var url = CTX + '/city';
        if (country) url += '?country=' + encodeURIComponent(country);
        ajax('GET', url, null, function (status, data) {
            if (status === 200) render(data);
            else alert('載入失敗 status=' + status);
        });
    }

    /** 修改（PUT 整筆）：用 prompt 取得新值，教學用簡化版 */
    window.onEdit = function (id) {
        // 先取單筆
        ajax('GET', CTX + '/city/' + id, null, function (s, data) {
            if (s !== 200) { alert('取資料失敗'); return; }
            var name = prompt('Name', data.name);
            if (name == null) return;
            var country = prompt('CountryCode (3碼)', data.countryCode);
            if (country == null) return;
            var district = prompt('District', data.district);
            if (district == null) return;
            var pop = prompt('Population', data.population);
            if (pop == null) return;
            ajax('PUT', CTX + '/city/' + id, {
                name: name, countryCode: country, district: district, population: parseInt(pop, 10)
            }, function (st, d) {
                alert('更新 status=' + st);
                reloadKeepFilter();
            });
        });
    };

    /** 只改人口（PATCH） */
    window.onPatchPop = function (id) {
        var pop = prompt('新人口數');
        if (pop == null) return;
        ajax('PATCH', CTX + '/city/' + id + '/population',
            { population: parseInt(pop, 10) },
            function (st, d) {
                alert('PATCH status=' + st);
                reloadKeepFilter();
            });
    };

    /** 刪除 */
    window.onDelete = function (id) {
        if (!confirm('確定刪除 id=' + id + '?')) return;
        ajax('DELETE', CTX + '/city/' + id, null, function (st, d) {
            alert('刪除 status=' + st);
            reloadKeepFilter();
        });
    };

    // 按鈕事件
    document.getElementById('btnSearch').addEventListener('click', function () {
        loadList(document.getElementById('filterCountry').value.trim());
    });
    document.getElementById('btnReload').addEventListener('click', function () {
        document.getElementById('filterCountry').value = '';
        loadList();
    });
    document.getElementById('btnCreate').addEventListener('click', function () {
        var body = {
            name: document.getElementById('newName').value,
            countryCode: document.getElementById('newCountry').value,
            district: document.getElementById('newDistrict').value,
            population: parseInt(document.getElementById('newPopulation').value, 10) || 0
        };
        ajax('POST', CTX + '/city', body, function (st, d) {
            alert('新增 status=' + st);
            if (st >= 200 && st < 300) {
                // 新增成功才清欄位；失敗時保留以便使用者修正
                clearCreateForm();
            }
            reloadKeepFilter();
        });
    });

    // 首次進來載入
    loadList();
</script>
</body>
</html>
