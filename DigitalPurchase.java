<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width,initial-scale=1">
  <meta name="theme-color" content="#111827">
  <title>ComicVerse — Digital Comics</title>
  <link rel="stylesheet" href="/style.css">
</head>
<body>
  <div id="toast" class="toast" role="status"></div>

  <header class="site-header">
    <a class="brand" href="#store"><span class="brand-mark">CV</span><span>COMICVERSE<small>COMICS • MANGA • GRAPHIC NOVELS</small></span></a>
    <nav class="top-nav">
      <button class="nav-link active" data-view="store">Store</button>
      <button class="nav-link" data-view="library">My Library</button>
      <button class="nav-link admin-entry" id="adminBtn">Admin dashboard</button>
    </nav>
    <div class="header-user"><span id="headerStatus">Guest</span><button class="btn btn-dark btn-small" id="accountBtn">Sign in</button></div>
  </header>

  <main id="storeView" class="store-shell view">
    <section class="store-hero">
      <div><span class="eyebrow">YOUR NEXT UNIVERSE STARTS HERE</span><h1>Stories worth<br><em>getting lost in.</em></h1><p>Discover independent comics, legendary heroes and new worlds.</p><button class="btn btn-orange" id="browseBtn">Explore collection <span>↗</span></button></div>
      <div class="hero-art"><div class="hero-orbit orbit-one"></div><div class="hero-orbit orbit-two"></div><div class="hero-book">COMIC<br><b>VERSE</b><small>ISSUE Nº 001</small></div><span class="hero-star star-a">✦</span><span class="hero-star star-b">✧</span></div>
    </section>
    <section class="section-head"><div><span class="eyebrow">THE COLLECTION</span><h2>Find your next favourite</h2></div><div class="store-filters"><input id="search" placeholder="Search title or author…"><select id="category"><option>All</option><option>Superhero</option><option>Manga</option><option>Fantasy</option><option>Classic</option></select><select id="seriesFilter"><option value="All">All series</option></select></div></section>
    <div id="products" class="product-grid"><div class="empty-state">Loading comics…</div></div>
    <section class="account-strip" id="accountPanel"><div><span class="eyebrow">YOUR PERSONAL SHELF</span><h2>One account. Every adventure.</h2><p>Sign in to buy digital editions and access your purchased books anytime.</p></div><div class="account-actions"><input id="authName" placeholder="Name (for registration)"><input id="authEmail" type="email" placeholder="Email address"><input id="authPassword" type="password" placeholder="Password (8+ characters)"><button id="registerBtn" class="btn btn-outline">Create account</button><button id="loginBtn" class="btn btn-orange">Sign in</button><button id="logoutBtn" class="btn btn-outline hidden">Sign out</button><span id="accountStatus" class="hint">Not signed in</span></div></section>
  </main>

  <main id="libraryView" class="store-shell view hidden">
    <section class="section-head"><div><span class="eyebrow">YOUR PURCHASES</span><h1>My Library</h1><p class="muted">Your paid digital editions, ready when you are.</p></div></section>
    <div id="library" class="library-list">Sign in to see your purchased books.</div>
  </main>

  <section id="adminView" class="admin-layout view hidden">
    <aside class="sidebar">
      <a class="side-brand" href="#"><span class="brand-mark">CV</span><span>COMICVERSE<small>CONTROL CENTER</small></span></a>
      <div class="side-label">WORKSPACE</div>
      <button class="side-link selected" data-section="overview"><span>▦</span> Overview</button>
      <button class="side-link" data-section="comics"><span>▤</span> Comics <b id="sideProductCount">0</b></button>
      <button class="side-link" data-section="orders"><span>▧</span> Orders</button>
      <button class="side-link" data-section="customers"><span>♙</span> Sales & purchases</button>
      <div class="side-spacer"></div>
      <button class="side-link" id="backToStore"><span>↗</span> View storefront</button>
      <button class="side-link side-logout" id="adminLogout"><span>⇥</span> Sign out</button>
      <div class="sidebar-foot"><span class="online-dot"></span> System operational</div>
    </aside>

    <div class="admin-main">
      <div class="admin-topbar"><div><span class="eyebrow">COMICVERSE / ADMIN</span><h1 id="sectionTitle">Overview</h1></div><div class="admin-top-actions"><span class="admin-avatar">A</span><div><b id="adminName">Administrator</b><small>Store admin</small></div></div></div>

      <section id="section-overview" class="admin-section">
        <div class="welcome-row"><div><h2>Good to see you.</h2><p>Here’s what’s happening with your comic store.</p></div><button class="btn btn-orange" id="quickAdd">＋ Add new comic</button></div>
        <div class="metric-grid">
          <article class="metric-card"><div class="metric-top"><span>Total comics</span><i>▤</i></div><strong id="metricProducts">—</strong><small>Published in store</small></article>
          <article class="metric-card"><div class="metric-top"><span>Total revenue</span><i>₹</i></div><strong id="metricRevenue">—</strong><small>Captured payments + orders</small></article>
          <article class="metric-card"><div class="metric-top"><span>Paid purchases</span><i>↗</i></div><strong id="metricSales">—</strong><small>Successful digital sales</small></article>
          <article class="metric-card"><div class="metric-top"><span>Pending payments</span><i>◷</i></div><strong id="metricPending">—</strong><small>Awaiting payment capture</small></article>
        </div>
        <div class="analytics-grid">
          <article class="dash-card chart-card"><div class="card-heading"><div><h3>Collection breakdown</h3><p>Comics by category</p></div><span class="live-tag">LIVE DATA</span></div><div id="categoryChart" class="bar-chart"></div></article>
          <article class="dash-card"><div class="card-heading"><div><h3>Store snapshot</h3><p>Current catalogue and orders</p></div></div><div class="snapshot-row"><span>Customer accounts with purchases</span><b id="metricCustomers">—</b></div><div class="snapshot-row"><span>Physical orders</span><b id="metricOrders">—</b></div><div class="snapshot-row"><span>Digital revenue</span><b id="metricDigitalRevenue">—</b></div><div class="snapshot-row"><span>Order revenue</span><b id="metricOrderRevenue">—</b></div></article>
        </div>
        <article class="dash-card"><div class="card-heading"><div><h3>Recent digital sales</h3><p>Latest captured customer purchases</p></div><button class="text-button" data-goto="customers">View all →</button></div><div class="table-wrap"><table><thead><tr><th>BOOK</th><th>CUSTOMER</th><th>AMOUNT</th><th>STATUS</th><th>DATE</th></tr></thead><tbody id="recentSales"><tr><td colspan="5">Loading sales…</td></tr></tbody></table></div></article>
      </section>

      <section id="section-comics" class="admin-section hidden">
        <div class="welcome-row"><div><h2>Comic catalogue</h2><p>Create, edit and manage your digital collection.</p></div><button class="btn btn-orange" id="addComicBtn">＋ Add comic</button></div>
        <div class="dash-card">
          <div class="toolbar-admin"><input id="adminSearch" placeholder="Search comics…"><select id="adminCategory"><option value="All">All categories</option><option>Superhero</option><option>Manga</option><option>Fantasy</option><option>Classic</option></select><span id="comicCountLabel"></span></div>
          <div class="table-wrap"><table><thead><tr><th>COMIC</th><th>CATEGORY</th><th>PRICE</th><th>STOCK</th><th>FILES</th><th>ACTIONS</th></tr></thead><tbody id="adminProducts"></tbody></table></div>
        </div>
        <div id="comicFormCard" class="dash-card hidden"><div class="card-heading"><div><h3 id="comicFormTitle">Add a comic</h3><p>Add a cover image, assign a series and upload PDF / EPUB editions.</p></div><button class="icon-button" id="closeComicForm">✕</button></div>
          <form id="comicForm" class="comic-form"><input type="hidden" id="editId"><label>Comic title<input id="formTitle" required placeholder="e.g. The Emerald Kingdom"></label><label>Author<input id="formAuthor" required placeholder="Author name"></label><label>Price (₹)<input id="formPrice" type="number" min="0" step="0.01" required></label><label>Stock<input id="formStock" type="number" min="0" required value="10"></label><label>Category<select id="formCategory"><option>Superhero</option><option>Manga</option><option>Fantasy</option><option>Classic</option></select></label><label>Cover text<input id="formCover" placeholder="Short cover title"></label><label>Series name<input id="formSeries" placeholder="e.g. Shadow Chronicles"></label><label>Series number<input id="formSeriesNumber" type="number" min="1" placeholder="1"></label><label class="file-field">Cover image (JPG / PNG / WEBP)<input id="formCoverImage" type="file" accept="image/jpeg,image/png,image/webp"></label><label class="file-field">PDF edition<input id="formPdf" type="file" accept=".pdf,application/pdf"></label><label class="file-field">EPUB edition<input id="formEpub" type="file" accept=".epub,application/epub+zip"></label><div class="form-actions"><button class="btn btn-orange" type="submit" id="saveComicBtn">Save comic</button><button class="btn btn-outline" type="button" id="cancelComic">Cancel</button></div></form>
        </div>
      </section>

      <section id="section-orders" class="admin-section hidden"><div class="welcome-row"><div><h2>Orders</h2><p>Customer orders placed through the store.</p></div></div><div class="dash-card"><div class="table-wrap"><table><thead><tr><th>ORDER</th><th>CUSTOMER</th><th>ITEMS</th><th>TOTAL</th><th>STATUS</th></tr></thead><tbody id="ordersTable"></tbody></table></div></div></section>

      <section id="section-customers" class="admin-section hidden"><div class="welcome-row"><div><h2>Sales & purchases</h2><p>Digital purchase ledger and payment status.</p></div></div><div class="dash-card"><div class="table-wrap"><table><thead><tr><th>BOOK</th><th>CUSTOMER</th><th>EMAIL</th><th>AMOUNT</th><th>STATUS</th><th>DATE</th></tr></thead><tbody id="purchasesTable"></tbody></table></div></div></section>
    </div>
  </section>

  <div id="adminLoginModal" class="modal hidden">
    <div class="modal-backdrop" data-close-login></div>
    <div class="login-card"><button class="modal-close" data-close-login>×</button><span class="brand-mark">CV</span><span class="eyebrow">RESTRICTED AREA</span><h2>Admin sign in</h2><p>Sign in to manage your ComicVerse store.</p><form id="adminLoginForm"><label>Admin username<input id="adminUsername" autocomplete="username" required placeholder="Username"></label><label>Password<input id="adminPassword" type="password" autocomplete="current-password" required placeholder="Password"></label><button class="btn btn-orange btn-full" type="submit">Sign in to dashboard</button><div id="loginError" class="form-error"></div></form></div>
  </div>

  <script src="https://checkout.razorpay.com/v1/checkout.js"></script>
  <script src="/app.js"></script>
</body>
</html>
