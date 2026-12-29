let products = [], orders = [], purchases = [], analytics = null, currentUser = null;
let wishlistIds = JSON.parse(localStorage.getItem('cv_wishlist') || '[]');
let cartIds = JSON.parse(localStorage.getItem('cv_cart') || '[]');
const $ = id => document.getElementById(id);
const money = n => '₹' + Number(n || 0).toLocaleString('en-IN');
const esc = value => String(value ?? '').replace(/[&<>"']/g, c => ({
  '&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'
}[c]));

function toast(message, type='success') {
  const el = $('toast');
  el.textContent = message;
  el.className = `toast show ${type}`;
  clearTimeout(window.toastTimer);
  window.toastTimer = setTimeout(() => el.className = 'toast', 3200);
}

async function api(url, options={}) {
  const headers = {...(options.headers || {})};
  if (!(options.body instanceof FormData)) headers['Content-Type'] = 'application/json';
  const response = await fetch(url, {credentials:'same-origin', ...options, headers});
  if (!response.ok) {
    let message = await response.text();
    try { const parsed = JSON.parse(message); message = parsed.error || parsed.message || message; } catch (_) {}
    throw new Error(message || `Request failed (${response.status})`);
  }
  if (response.status === 204) return null;
  const text = await response.text();
  if (!text.trim()) return null;
  try { return JSON.parse(text); } catch (_) { return text; }
}

function showView(name) {
  ['store','library','admin'].forEach(v => $(`${v}View`).classList.toggle('hidden', v !== name));
  document.querySelectorAll('.nav-link[data-view]').forEach(b => b.classList.toggle('active', b.dataset.view === name));
  window.scrollTo({top:0,behavior:'smooth'});
}

function showAdminSection(name) {
  document.querySelectorAll('.admin-section').forEach(s => s.classList.toggle('hidden', s.id !== `section-${name}`));
  document.querySelectorAll('.side-link[data-section]').forEach(b => b.classList.toggle('selected', b.dataset.section === name));
  const titles = {overview:'Overview',comics:'Comics',orders:'Orders',customers:'Sales & purchases'};
  $('sectionTitle').textContent = titles[name] || 'Overview';
  if (name === 'comics') renderAdminProducts();
  if (name === 'orders') renderOrders();
  if (name === 'customers') loadPurchases();
}

function filteredProducts(admin=false) {
  const q = ($(admin ? 'adminSearch' : 'search')?.value || '').trim().toLowerCase();
  const cat = $(admin ? 'adminCategory' : 'category')?.value || 'All';
  const series = !admin && $('seriesFilter') ? $('seriesFilter').value : 'All';
  return products.filter(p => (`${p.title} ${p.author} ${p.seriesName || ''}`).toLowerCase().includes(q)
    && (cat === 'All' || p.category === cat)
    && (series === 'All' || (p.seriesName || '') === series));
}

async function loadProducts() {
  products = await api('/api/products');
  renderStore();
  refreshSeriesFilter();
  renderCart();
  renderWishlist();
  $('sideProductCount').textContent = products.length;
}

function refreshSeriesFilter() {
  const select = $('seriesFilter');
  if (!select) return;
  const selected = select.value || 'All';
  const names = [...new Set(products.map(p => (p.seriesName || '').trim()).filter(Boolean))].sort();
  select.innerHTML = '<option value="All">All series</option>' + names.map(n => `<option value="${esc(n)}">${esc(n)}</option>`).join('');
  select.value = names.includes(selected) ? selected : 'All';
}
function productCard(p) {
  return `<article class="comic-card">
    <div class="comic-cover cover-${esc(p.category).toLowerCase()} ${p.coverImageUrl ? 'has-cover-image' : ''}" ${p.coverImageUrl ? `style="background-image:url('${esc(p.coverImageUrl)}')"` : ''}><span>${esc(p.category)}</span><strong>${esc(p.coverText || p.title)}</strong><small>${p.seriesName ? `${esc(p.seriesName)}${p.seriesNumber ? ' · '+esc(p.seriesNumber) : ''}` : 'COMICVERSE EDITION'}</small></div>
    <div class="comic-card-body"><div class="comic-meta">${esc(p.category)} <span>${Number(p.stock)>0?'AVAILABLE':'DIGITAL'}</span></div><h3>${esc(p.title)}</h3><p>by ${esc(p.author)}</p><div class="comic-buy-row"><b>${money(p.price)}</b><button class="btn btn-outline btn-small" onclick="toggleWishlist(${p.id})">${wishlistIds.includes(p.id)?'♥':'♡'}</button><button class="btn btn-outline btn-small" onclick="addToCart(${p.id})">＋ Cart</button><button class="btn btn-orange btn-small" onclick="buyDigital(${p.id})">Buy now ↗</button></div></div>
  </article>`;
}
function renderStore() {
  $('products').innerHTML = filteredProducts().map(productCard).join('') || '<div class="empty-state">No comics match your search.</div>';
  updateCommerceCounts();
}

async function loadAdminData() {
  const [a] = await Promise.all([
    api('/api/admin/analytics')
  ]);
  analytics = a;
  await loadProducts();
  orders = await api('/api/orders');
  renderAnalytics();
  renderOrders();
}

function renderAnalytics() {
  if (!analytics) return;
  $('metricProducts').textContent = analytics.productCount ?? products.length;
  $('metricRevenue').textContent = money(analytics.totalRevenue);
  $('metricSales').textContent = analytics.paidPurchases ?? 0;
  $('metricPending').textContent = analytics.pendingPurchases ?? 0;
  $('metricCustomers').textContent = analytics.customerCount ?? 0;
  $('metricOrders').textContent = analytics.orderCount ?? 0;
  $('metricDigitalRevenue').textContent = money(analytics.digitalRevenue);
  $('metricOrderRevenue').textContent = money(analytics.orderRevenue);
  const cats = analytics.categoryCounts || {};
  const max = Math.max(1, ...Object.values(cats).map(Number));
  $('categoryChart').innerHTML = Object.entries(cats).map(([name,count]) => `
    <div class="bar-item"><div class="bar-label"><span>${esc(name)}</span><b>${count}</b></div><div class="bar-track"><i style="width:${Math.max(4,Number(count)/max*100)}%"></i></div></div>
  `).join('') || '<p class="muted">No catalogue data yet.</p>';
  $('recentSales').innerHTML = (analytics.recentSales || []).map(s => `
    <tr><td><b>${esc(s.book)}</b></td><td>${esc(s.customer)}</td><td>${money(s.amount)}</td><td><span class="status-pill paid">${esc(s.status)}</span></td><td>${formatDate(s.date)}</td></tr>
  `).join('') || '<tr><td colspan="5" class="table-empty">No captured sales yet.</td></tr>';
}

function formatDate(value) {
  if (!value) return '—';
  const d = new Date(value);
  return Number.isNaN(d.getTime()) ? esc(value) : d.toLocaleDateString('en-IN',{day:'2-digit',month:'short',year:'numeric'});
}

function renderAdminProducts() {
  const list = filteredProducts(true);
  $('comicCountLabel').textContent = `${list.length} comics`;
  $('adminProducts').innerHTML = list.map(p => `
    <tr><td><div class="table-book">${p.coverImageUrl ? `<img class="mini-cover-image" src="${esc(p.coverImageUrl)}" alt="Cover">` : `<span class="mini-cover">${esc((p.coverText || p.title).slice(0,2).toUpperCase())}</span>`}<div><b>${esc(p.title)}</b><small>${esc(p.author)}${p.seriesName ? ' · '+esc(p.seriesName)+(p.seriesNumber?' #'+esc(p.seriesNumber):'') : ''}</small></div></div></td><td><span class="category-pill">${esc(p.category)}</span></td><td><b>${money(p.price)}</b></td><td>${p.stock}</td><td><span class="file-state">${p.pdfAvailable || p.pdfPath ? 'PDF ' : ''}${p.epubAvailable || p.epubPath ? 'EPUB' : ''}${!(p.pdfAvailable||p.pdfPath||p.epubAvailable||p.epubPath)?'—':''}</span></td><td><div class="table-actions"><button class="action-edit" onclick="editComic(${p.id})">Edit</button><button class="action-delete" onclick="deleteComic(${p.id})">Delete</button></div></td></tr>
  `).join('') || '<tr><td colspan="6" class="table-empty">No comics found. Add your first comic.</td></tr>';
}

function renderOrders() {
  $('ordersTable').innerHTML = orders.map(o => `
    <tr><td>#${o.id}</td><td>${esc(o.customerName)}</td><td>${esc(o.itemsSummary)}</td><td>${money(o.total)}</td><td><span class="status-pill">${esc(o.status)}</span></td></tr>
  `).join('') || '<tr><td colspan="5" class="table-empty">No orders yet.</td></tr>';
}

async function loadPurchases() {
  try {
    purchases = await api('/api/admin/purchases');
    $('purchasesTable').innerHTML = purchases.map(p => `
      <tr><td><b>${esc(p.book)}</b></td><td>${esc(p.customer)}</td><td>${esc(p.email)}</td><td>${money(p.amount)}</td><td><span class="status-pill ${p.status==='PAID'?'paid':''}">${esc(p.status)}</span></td><td>${formatDate(p.paidAt || p.createdAt)}</td></tr>
    `).join('') || '<tr><td colspan="6" class="table-empty">No digital purchases yet.</td></tr>';
  } catch(e) { toast(e.message,'error'); }
}

function openLogin() {
  $('loginError').textContent = '';
  $('adminLoginModal').classList.remove('hidden');
  $('adminUsername').focus();
}
function closeLogin() { $('adminLoginModal').classList.add('hidden'); }

$('adminBtn').onclick = async () => {
  try {
    const me = await api('/api/auth/me');
    if (me.role === 'ADMIN') return enterAdmin(me);
    openLogin();
  } catch (_) { openLogin(); }
};

$('adminLoginForm').onsubmit = async e => {
  e.preventDefault();
  $('loginError').textContent = '';
  try {
    const result = await api('/api/auth/login',{method:'POST',body:JSON.stringify({
      username:$('adminUsername').value.trim(),password:$('adminPassword').value
    })});
    if (result.role !== 'ADMIN') throw new Error('This account is not an administrator.');
    closeLogin();
    enterAdmin(result);
  } catch(err) { $('loginError').textContent = err.message; }
};

document.querySelectorAll('[data-close-login]').forEach(el => el.onclick = closeLogin);

async function enterAdmin(me) {
  currentUser = me;
  $('adminName').textContent = me.name || 'Administrator';
  showView('admin');
  showAdminSection('overview');
  try {
    await loadAdminData();
    toast('Welcome to your dashboard.');
  } catch(e) { toast('Dashboard could not load: '+e.message,'error'); }
}

document.querySelectorAll('.side-link[data-section]').forEach(b => b.onclick = () => showAdminSection(b.dataset.section));
document.querySelectorAll('[data-goto]').forEach(b => b.onclick = () => showAdminSection(b.dataset.goto));
$('runStorageMigration').onclick = async () => {
  const button = $('runStorageMigration');
  const output = $('storageMigrationResult');
  if (!confirm('Start storage migration? This will copy available legacy files into Neon and update their product paths.')) return;
  button.disabled = true;
  button.textContent = 'Migrating…';
  output.classList.remove('hidden');
  output.textContent = 'Migration running. Keep this page open…';
  try {
    const result = await api('/api/admin/books/storage/migrate', {method:'POST'});
    output.textContent = [
      'Storage: ' + (result.storage || 'Neon PostgreSQL'),
      'Migrated files: ' + (result.migratedFiles ?? 0),
      'Already persistent: ' + (result.alreadyPersistentFiles ?? 0),
      'Missing legacy files: ' + (result.missingLegacyFiles ?? 0),
      ...(result.missingFiles?.length ? ['', 'Missing file references:', ...result.missingFiles] : [])
    ].join('\\n');
    toast('Storage migration completed.');
  } catch (error) {
    output.textContent = 'Migration failed: ' + error.message;
    toast(error.message, 'error');
  } finally {
    button.disabled = false;
    button.textContent = 'Migrate files to Neon';
  }
};
$('quickAdd').onclick = $('addComicBtn').onclick = () => openComicForm();
$('backToStore').onclick = () => showView('store');
$('browseBtn').onclick = () => $('products').scrollIntoView({behavior:'smooth'});
document.querySelectorAll('.nav-link[data-view]').forEach(b => b.onclick = async () => {
  if (b.dataset.view === 'library') { showView('library'); await refreshAccount(); }
  else showView(b.dataset.view);
});

$('adminLogout').onclick = async () => {
  try { await api('/api/auth/logout',{method:'POST'}); } catch (_) {}
  currentUser = null;
  showView('store');
  toast('Signed out.');
};

// -------------------- COMIC CRUD --------------------

function openComicForm(product=null) {
  $('comicForm').reset();
  $('editId').value = product?.id || '';
  $('comicFormTitle').textContent = product ? 'Edit comic' : 'Add a comic';
  $('saveComicBtn').textContent = product ? 'Update comic' : 'Save comic';
  if (product) {
    $('formTitle').value = product.title || '';
    $('formAuthor').value = product.author || '';
    $('formPrice').value = product.price;
    $('formStock').value = product.stock;
    $('formCategory').value = product.category || 'Superhero';
    $('formCover').value = product.coverText || '';
    $('formSeries').value = product.seriesName || '';
    $('formSeriesNumber').value = product.seriesNumber || '';
  }
  $('comicFormCard').classList.remove('hidden');
  $('comicFormCard').scrollIntoView({behavior:'smooth',block:'start'});
}
function closeComicForm() { $('comicFormCard').classList.add('hidden'); }
$('closeComicForm').onclick = $('cancelComic').onclick = closeComicForm;

function editComic(id) {
  const p = products.find(x => x.id === id);
  if (p) openComicForm(p);
}

async function deleteComic(id) {
  const p = products.find(x => x.id === id);
  if (!p || !confirm(`Delete "${p.title}"? This cannot be undone.`)) return;
  try {
    await api(`/api/products/${id}`,{method:'DELETE'});
    products = await api('/api/products');
    renderStore(); renderAdminProducts();
    $('sideProductCount').textContent = products.length;
    $('metricProducts').textContent = products.length;
    toast('Comic deleted.');
  } catch(e) { toast(e.message,'error'); }
}

$('comicForm').onsubmit = async e => {
  e.preventDefault();
  const id = $('editId').value;
  const data = {
    title:$('formTitle').value.trim(),
    author:$('formAuthor').value.trim(),
    price:Number($('formPrice').value),
    stock:Number($('formStock').value),
    category:$('formCategory').value,
    coverText:$('formCover').value.trim(),
    seriesName:$('formSeries').value.trim(),
    seriesNumber:$('formSeriesNumber').value ? Number($('formSeriesNumber').value) : null
  };
  if (!data.title || !data.author || data.price < 0 || data.stock < 0) return toast('Enter valid comic details.','error');
  try {
    let saved;
    if (id) {
      saved = await api(`/api/products/${id}`,{method:'PUT',body:JSON.stringify(data)});
    } else {
      saved = await api('/api/products',{method:'POST',body:JSON.stringify(data)});
    }
    const pdf = $('formPdf').files[0], epub = $('formEpub').files[0], cover = $('formCoverImage').files[0];
    if (pdf || epub || cover) {
      const fd = new FormData();
      if (pdf) fd.append('pdf',pdf);
      if (epub) fd.append('epub',epub);
      if (cover) fd.append('cover',cover);
      await api(`/api/admin/books/${saved.id || id}/files`,{method:'POST',body:fd});
    }
    closeComicForm();
    await loadProducts();
    renderAdminProducts();
    $('metricProducts').textContent = products.length;
    toast(id ? 'Comic updated successfully.' : 'Comic added successfully.');
  } catch(err) { toast(err.message,'error'); }
};

$('adminSearch').oninput = renderAdminProducts;
$('adminCategory').onchange = renderAdminProducts;
$('search').oninput = renderStore;
$('category').onchange = renderStore;
$('seriesFilter').onchange = renderStore;

// -------------------- WISHLIST / CART --------------------
function persistCommerce() {
  localStorage.setItem('cv_wishlist', JSON.stringify(wishlistIds));
  localStorage.setItem('cv_cart', JSON.stringify(cartIds));
  updateCommerceCounts();
}
function updateCommerceCounts() {
  if ($('wishlistCount')) $('wishlistCount').textContent = wishlistIds.length;
  if ($('cartCount')) $('cartCount').textContent = cartIds.length;
}
function toggleWishlist(id) {
  wishlistIds = wishlistIds.includes(id) ? wishlistIds.filter(x => x !== id) : [...wishlistIds, id];
  persistCommerce(); renderStore(); renderWishlist();
  toast(wishlistIds.includes(id) ? 'Added to wishlist.' : 'Removed from wishlist.');
}
function addToCart(id) {
  if (!cartIds.includes(id)) cartIds.push(id);
  persistCommerce(); renderCart(); toast('Comic added to cart.');
}
function renderWishlist() {
  const items = products.filter(p => wishlistIds.includes(p.id));
  $('wishlistItems').innerHTML = items.map(productCard).join('') || '<div class="empty-state">Your wishlist is empty.</div>';
}
function renderCart() {
  const items = products.filter(p => cartIds.includes(p.id));
  $('cartItems').innerHTML = items.map(p => `<div class="cart-row"><div class="cart-cover">CV</div><div class="cart-info"><b>${esc(p.title)}</b><small>${esc(p.author)} · ${money(p.price)}</small></div><strong>${money(p.price)}</strong><button class="btn btn-outline btn-small" onclick="removeFromCart(${p.id})">Remove</button></div>`).join('') || '<div class="empty-state">Your cart is empty. Add comics from the collection.</div>';
  $('cartTotal').textContent = money(items.reduce((sum,p)=>sum+Number(p.price||0),0));
  $('checkoutCart').disabled = !items.length;
}
function removeFromCart(id) { cartIds=cartIds.filter(x=>x!==id);persistCommerce();renderCart(); }
function openCommerce(which) {
  $('wishlistPanel').classList.toggle('hidden', which!=='wishlist');
  $('cartPanel').classList.toggle('hidden', which!=='cart');
  $('products').classList.toggle('hidden', which!=='store');
  document.querySelector('.store-hero').classList.toggle('hidden', which!=='store');
  document.querySelector('.store-shell > .section-head').classList.toggle('hidden', which!=='store');
  if(which==='wishlist') renderWishlist();
  if(which==='cart') renderCart();
  window.scrollTo({top:0,behavior:'smooth'});
}
$('wishlistNav').onclick=()=>openCommerce('wishlist');
$('cartNav').onclick=()=>openCommerce('cart');
$('closeWishlist').onclick=()=>openCommerce('store');
$('closeCart').onclick=()=>openCommerce('store');

// -------------------- CUSTOMER AUTH / LIBRARY --------------------

function authPayload() {
  return {name:$('authName').value,email:$('authEmail').value,password:$('authPassword').value};
}
async function refreshAccount() {
  try {
    const me = await api('/api/auth/me');
    currentUser = me;
    $('headerStatus').textContent = me.name || me.role;
    $('accountBtn').textContent = 'Account';
    $('accountStatus').textContent = `Signed in as ${me.name} (${me.role})`;
    $('logoutBtn').classList.remove('hidden');
    $('registerBtn').classList.add('hidden');
    $('loginBtn').classList.add('hidden');
    if (me.role === 'CUSTOMER') await loadLibrary();
    else $('library').textContent = 'Admin account. Digital customer library is separate.';
  } catch(_) {
    currentUser = null;
    $('headerStatus').textContent = 'Guest';
    $('accountBtn').textContent = 'Sign in';
    $('accountStatus').textContent = 'Not signed in';
    $('logoutBtn').classList.add('hidden');
    $('registerBtn').classList.remove('hidden');
    $('loginBtn').classList.remove('hidden');
    $('library').textContent = 'Sign in to see your purchased books.';
  }
}
$('accountBtn').onclick = () => { showView('store'); $('accountPanel').scrollIntoView({behavior:'smooth'}); };
$('registerBtn').onclick = async () => {
  try {
    await api('/api/auth/register',{method:'POST',body:JSON.stringify(authPayload())});
    toast('Account created. Please sign in.');
  } catch(e) { toast(e.message,'error'); }
};
$('loginBtn').onclick = async () => {
  try {
    await api('/api/auth/login',{method:'POST',body:JSON.stringify(authPayload())});
    await refreshAccount(); toast('Signed in successfully.');
  } catch(e) { toast(e.message,'error'); }
};
$('logoutBtn').onclick = async () => {
  await api('/api/auth/logout',{method:'POST'}); await refreshAccount(); toast('Signed out.');
};
async function loadLibrary() {
  try {
    const list = await api('/api/payments/my-library');
    $('library').innerHTML = list.map(b => `<article class="library-item"><div class="library-cover">CV</div><div class="library-info"><b>${esc(b.title)}</b><small>${esc(b.author)}</small><span>Purchased ${formatDate(b.purchasedAt)}</span></div><div class="library-downloads">${b.pdfAvailable?`<a class="btn btn-outline btn-small" href="/api/downloads/${b.productId}/pdf">PDF ↓</a>`:''}${b.epubAvailable?`<a class="btn btn-outline btn-small" href="/api/downloads/${b.productId}/epub">EPUB ↓</a>`:''}</div></article>`).join('') || '<div class="empty-state">Your library is empty. Purchase a digital comic to see it here.</div>';
  } catch(e) { $('library').textContent = 'Could not load library: '+e.message; }
}

async function buyDigital(id) {
  try {
    const me = await api('/api/auth/me');
    if (me.role !== 'CUSTOMER') return toast('Sign in with a customer account to purchase.','error');
    const order = await api('/api/payments/create-order',{method:'POST',body:JSON.stringify({productId:id})});
    if (typeof Razorpay === 'undefined') throw new Error('Razorpay checkout could not load.');
    const checkout = new Razorpay({
      key:order.keyId,amount:order.amount,currency:order.currency,
      name:'ComicVerse',description:order.productTitle,order_id:order.orderId,
      handler:async response => {
        try {
          await api('/api/payments/verify',{method:'POST',body:JSON.stringify(response)});
          toast('Payment verified. Book unlocked!');
          await loadLibrary();
        } catch(e) { toast('Payment verification failed: '+e.message,'error'); }
      },
      theme:{color:'#f36b35'}
    });
    checkout.open();
  } catch(e) { toast(e.message,'error'); }
}

async function checkoutCart() {
  try {
    const me = await api('/api/auth/me');
    if (me.role !== 'CUSTOMER') return toast('Sign in with a customer account to checkout.','error');
    const ids = products.filter(p=>cartIds.includes(p.id)).map(p=>p.id);
    if (!ids.length) return toast('Your cart is empty.','error');
    const order = await api('/api/payments/create-cart-order',{method:'POST',body:JSON.stringify({productIds:ids})});
    if (typeof Razorpay === 'undefined') throw new Error('Razorpay checkout could not load.');
    const checkout = new Razorpay({
      key:order.keyId,amount:order.amount,currency:order.currency,name:'ComicVerse',
      description:order.productTitle,order_id:order.orderId,
      prefill:{name:order.customerName,email:order.customerEmail},
      handler:async response=>{
        try {
          await api('/api/payments/verify',{method:'POST',body:JSON.stringify(response)});
          cartIds=[];persistCommerce();renderCart();await loadLibrary();
          toast('Payment verified! All comics unlocked in My Library.');
          openCommerce('store');showView('library');
        } catch(e){toast('Payment verification failed: '+e.message,'error');}
      },theme:{color:'#f36b35'}
    });
    checkout.open();
  } catch(e){toast(e.message,'error');}
}
$('checkoutCart').onclick=checkoutCart;

// -------------------- STARTUP --------------------
async function init() {
  try { await loadProducts(); } catch(e) { console.error(e); }
  await refreshAccount();
}
init();
