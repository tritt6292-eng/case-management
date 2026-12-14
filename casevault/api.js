/* CaseVault - lớp gọi API backend.
   Địa chỉ backend: cùng host với trang web, cổng 8080 (localhost -> localhost, 127.0.0.1 -> 127.0.0.1)
   để cookie phiên và cookie CSRF dùng chung được. Đổi bằng cách đặt window.CV_API_BASE trước khi nạp file này. */
(function () {
  const BASE = window.CV_API_BASE ||
    (/^https?:$/.test(location.protocol) ? `${location.protocol}//${location.hostname}:8080` : 'http://localhost:8080');

  function getCookie(name) {
    const m = document.cookie.match(new RegExp('(?:^|; )' + name + '=([^;]*)'));
    return m ? decodeURIComponent(m[1]) : null;
  }

  async function api(path, { method = 'GET', body } = {}) {
    const headers = { Accept: 'application/json' };
    if (body !== undefined) headers['Content-Type'] = 'application/json';

    if (method !== 'GET') {
      if (!getCookie('XSRF-TOKEN')) {
        // Lần đầu: gọi me để backend cấp cookie XSRF-TOKEN (401 là bình thường)
        await fetch(BASE + '/api/auth/me', { credentials: 'include' }).catch(() => {});
      }
      const token = getCookie('XSRF-TOKEN');
      if (token) headers['X-XSRF-TOKEN'] = token;
    }

    const res = await fetch(BASE + path, {
      method,
      headers,
      credentials: 'include',
      body: body !== undefined ? JSON.stringify(body) : undefined
    });

    const data = res.status === 204 ? null : await res.json().catch(() => null);
    if (!res.ok) {
      const err = new Error((data && data.message) || 'Có lỗi hệ thống, vui lòng thử lại');
      err.status = res.status;
      err.code = data && data.code;
      // Phiên hết hạn: báo cho giao diện đưa người dùng về màn hình đăng nhập
      if (res.status === 401 && !path.startsWith('/api/auth/')) {
        window.dispatchEvent(new Event('cv-unauthorized'));
      }
      throw err;
    }
    return data;
  }

  window.api = api;
  window.API_BASE = BASE;
})();
