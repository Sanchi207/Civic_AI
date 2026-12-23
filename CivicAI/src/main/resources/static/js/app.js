const API = '/api/complaints';
let civicMap, civicMarker, adminComplaints = [];

function setMessage(id, text, good=false) {
  const el = document.getElementById(id);
  if (el) { el.textContent = text; el.style.color = good ? '#16845b' : '#b33b3b'; }
}

function initMap() {
  const mapEl = document.getElementById('map');
  if (!mapEl || typeof L === 'undefined') return;
  civicMap = L.map('map').setView([23.2599, 77.4126], 12); // Bhopal default view
  L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    attribution: '&copy; OpenStreetMap contributors'
  }).addTo(civicMap);
  civicMap.on('click', e => setLocation(e.latlng.lat, e.latlng.lng));
}
function setLocation(lat, lng) {
  document.getElementById('latitude').value = lat;
  document.getElementById('longitude').value = lng;
  document.getElementById('locationText').textContent = `${lat.toFixed(5)}, ${lng.toFixed(5)}`;
  if (civicMarker) civicMarker.setLatLng([lat,lng]);
  else if (civicMap) civicMarker = L.marker([lat,lng]).addTo(civicMap);
  if (civicMap) civicMap.setView([lat,lng], 15);
}

const complaintForm = document.getElementById('complaintForm');
if (complaintForm) {
  initMap();
  document.getElementById('gpsBtn').addEventListener('click', () => {
    if (!navigator.geolocation) return setMessage('formMessage', 'Geolocation is not supported by this browser.');
    navigator.geolocation.getCurrentPosition(pos => setLocation(pos.coords.latitude, pos.coords.longitude),
      () => setMessage('formMessage', 'Could not access GPS. Allow location permission or click your location on the map.'));
  });
  complaintForm.addEventListener('submit', async e => {
    e.preventDefault();
    const btn = document.getElementById('submitBtn');
    btn.disabled = true; btn.textContent = 'Submitting...';
    try {
      const data = new FormData(complaintForm);
      const res = await fetch(API, { method:'POST', body:data });
      const result = await res.json();
      if (!res.ok) throw new Error(result.error || 'Could not submit complaint');
      setMessage('formMessage', `Complaint submitted! Your complaint ID is #${result.id}. Save this ID to track it.`, true);
      complaintForm.reset();
      document.getElementById('locationText').textContent = 'Location not added yet.';
      if (civicMarker && civicMap) { civicMap.removeLayer(civicMarker); civicMarker=null; }
    } catch(err) { setMessage('formMessage', err.message); }
    finally { btn.disabled=false; btn.textContent='Submit complaint →'; }
  });
}

async function loadAdmin() {
  const rows = document.getElementById('complaintRows');
  if (!rows) return;
  try {
    const [r, s] = await Promise.all([fetch(API), fetch(API+'/stats')]);
    if (!r.ok || !s.ok) throw new Error('Could not load dashboard');
    adminComplaints = await r.json();
    const stats = await s.json();
    document.getElementById('totalCount').textContent=stats.total;
    document.getElementById('pendingCount').textContent=stats.pending;
    document.getElementById('progressCount').textContent=stats.inProgress;
    document.getElementById('resolvedCount').textContent=stats.resolved;
    renderAdmin();
  } catch(e) { rows.innerHTML='<tr><td colspan="8">Unable to load. Check that the backend and database are running.</td></tr>'; }
}
function renderAdmin() {
  const rows = document.getElementById('complaintRows');
  const q=(document.getElementById('searchBox')?.value||'').toLowerCase();
  const status=document.getElementById('statusFilter')?.value||'';
  const list=adminComplaints.filter(c => (!status||c.status===status) &&
    (`${c.id} ${c.title} ${c.citizenName} ${c.department} ${c.category}`.toLowerCase().includes(q)));
  if (!list.length) { rows.innerHTML='<tr><td colspan="8">No complaints found.</td></tr>'; return; }
  rows.innerHTML=list.map(c=>`<tr>
    <td>#${c.id}</td><td><b>${esc(c.title)}</b><br><small>${esc(c.description||'')}</small></td>
    <td>${esc(c.category)}<br><small>${esc(c.department)}</small></td><td>${esc(c.citizenName)}<br><small>${esc(c.mobile)}</small></td>
    <td><select aria-label="Update priority for complaint ${c.id}" onchange="updatePriority(${c.id},this.value)">
      ${['LOW','MEDIUM','HIGH','CRITICAL'].map(x=>`<option ${c.priority===x?'selected':''}>${x}</option>`).join('')}
    </select></td>
    <td>${c.possibleDuplicate ? `<b style="color:#b7791f">Possible duplicate</b><br><small>Match: #${c.duplicateOfComplaintId ?? '—'} · ${c.similarityScore ?? 0}%</small><br><small>${esc(c.duplicateReviewStatus||'PENDING_REVIEW')}</small><br><button class="btn btn-light" onclick="reviewDuplicate(${c.id},'CONFIRMED')">Confirm</button> <button class="btn btn-light" onclick="reviewDuplicate(${c.id},'REJECTED')">Not duplicate</button>` : 'No match flagged'}</td>
    <td><span class="status ${c.status}">${c.status.replace('_',' ')}</span></td>
    <td><select aria-label="Update status for complaint ${c.id}" onchange="updateStatus(${c.id},this.value)">
      ${['PENDING','IN_PROGRESS','RESOLVED','REJECTED'].map(x=>`<option ${c.status===x?'selected':''}>${x}</option>`).join('')}
    </select></td></tr>`).join('');
}
function esc(v) { return String(v??'').replace(/[&<>"']/g, ch=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[ch])); }

async function updatePriority(id,priority) {
  try {
    const res=await fetch(`${API}/${id}/priority`,{method:'PATCH',headers:{'Content-Type':'application/json'},body:JSON.stringify({priority})});
    const data=await res.json(); if(!res.ok) throw new Error(data.error||'Priority update failed');
    await loadAdmin();
  } catch(e) { alert(e.message); }
}

async function updateStatus(id,status) {
  try {
    const res=await fetch(`${API}/${id}/status`,{method:'PATCH',headers:{'Content-Type':'application/json'},body:JSON.stringify({status})});
    const data=await res.json(); if(!res.ok) throw new Error(data.error||'Update failed');
    await loadAdmin();
  } catch(e) { alert(e.message); }
}
if (document.getElementById('complaintRows')) {
  document.getElementById('searchBox').addEventListener('input',renderAdmin);
  document.getElementById('statusFilter').addEventListener('change',renderAdmin);
  loadAdmin();
}

const trackForm=document.getElementById('trackForm');
if(trackForm) trackForm.addEventListener('submit',async e=>{
  e.preventDefault();
  const id=document.getElementById('trackId').value, box=document.getElementById('trackResult');
  box.innerHTML='<p>Searching...</p>';
  try {
    const res=await fetch(`${API}/${id}`), c=await res.json();
    if(!res.ok) throw new Error(c.error||'Complaint not found');
    const stages=['PENDING','IN_PROGRESS','RESOLVED'];
    box.innerHTML=`<div class="result-card"><h3>Complaint #${c.id} · ${esc(c.title)}</h3>
      <p><b>Category:</b> ${esc(c.category)} &nbsp; <b>Department:</b> ${esc(c.department)}</p>
      <p><b>Reported by:</b> ${esc(c.citizenName)} · ${esc(c.mobile)}</p>
      <p><b>Submitted:</b> ${new Date(c.createdAt).toLocaleString()}</p>
      <p><b>Current status:</b> <span class="status ${c.status}">${c.status.replace('_',' ')}</span></p>
      <p><b>Priority:</b> ${esc(c.priority)}</p>
      ${c.imagePath?`<img class="result-image" src="${c.imagePath}" alt="Complaint photograph">`:''}
      <div class="timeline">${stages.map(s=>`<span class="${stages.indexOf(s)<=stages.indexOf(c.status)?'active':''}">${s.replace('_',' ')}</span>`).join('')}</div></div>`;
  } catch(err) { box.innerHTML=`<p class="message">${esc(err.message)}</p>`; }
});


// Authentication flows
async function currentUser() {
  const r = await fetch('/api/auth/me');
  if (!r.ok) return null;
  return await r.json();
}
const loginForm = document.getElementById('loginForm');
if (loginForm) loginForm.addEventListener('submit', async e => {
  e.preventDefault();
  setMessage('authMessage','Signing in...',true);
  try {
    const r=await fetch('/api/auth/login',{method:'POST',headers:{'Content-Type':'application/json'},
      body:JSON.stringify({email:document.getElementById('email').value,password:document.getElementById('password').value})});
    const d=await r.json(); if(!r.ok) throw new Error(d.error||'Login failed');
    location.href=d.redirect;
  } catch(err){setMessage('authMessage',err.message);}
});
const signupForm=document.getElementById('signupForm');
if(signupForm) signupForm.addEventListener('submit',async e=>{
  e.preventDefault(); const f=new FormData(signupForm);
  if(f.get('password')!==f.get('confirmPassword')) return setMessage('authMessage','Passwords do not match.');
  try {
    const r=await fetch('/api/auth/signup',{method:'POST',headers:{'Content-Type':'application/json'},
      body:JSON.stringify({fullName:f.get('fullName'),mobile:f.get('mobile'),email:f.get('email'),password:f.get('password')})});
    const d=await r.json(); if(!r.ok) throw new Error(d.error||'Signup failed');
    setMessage('authMessage','Account created. Redirecting to login...',true);
    setTimeout(()=>location.href='/login.html',900);
  } catch(err){setMessage('authMessage',err.message);}
});
async function logout(){
  await fetch('/api/auth/logout',{method:'POST'});
  location.href='/login.html';
}
async function reviewDuplicate(id,decision){
  try{
    const r=await fetch(`${API}/${id}/duplicate-review`,{method:'PATCH',headers:{'Content-Type':'application/json'},body:JSON.stringify({decision})});
    const d=await r.json();if(!r.ok)throw new Error(d.error||'Review failed');
    await loadAdmin();
  }catch(e){alert(e.message);}
}
(async()=>{
  const isCitizenPage=!!document.getElementById('complaintForm')||!!document.getElementById('trackForm');
  const isAdminPage=!!document.getElementById('complaintRows');
  if(!isCitizenPage&&!isAdminPage)return;
  try{
    const user=await currentUser();
    if(!user){location.href='/login.html';return;}
    if(isAdminPage&&user.role!=='ADMIN'){alert('Administrator access only.');location.href='/';return;}
    if(isAdminPage) await loadAdmin();
    if(isCitizenPage&&user.role!=='CITIZEN'){location.href='/admin.html';return;}
    const name=document.querySelector('[name="citizenName"]');
    const mobile=document.querySelector('[name="mobile"]');
    if(name)name.value=user.fullName;
    if(mobile)mobile.value=user.mobile;
  }catch(e){location.href='/login.html';}
})();
