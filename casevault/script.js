/* CaseVault */
window.CV={};

/* ===== Trang chủ ===== */
(function(){
const ON=()=>!document.body.classList.contains('in-app')&&!document.body.classList.contains('in-auth');

const $=(s,e=document)=>e.querySelector(s),$$=(s,e=document)=>[...e.querySelectorAll(s)];
const SC=$$('.scene'),NM=['home','case','archive','progress'];let cur=-1,lock=false;
function go(i,now){i=Math.max(0,Math.min(SC.length-1,i));if(i===cur||(lock&&!now))return;
 const d=i>cur?1:-1;lock=true;
 SC.forEach((s,k)=>{s.style.setProperty('--d',d);s.classList.toggle('on',k===i)});
 document.getElementById('landing').dataset.s=i;$$('.dot').forEach((e,k)=>e.classList.toggle('on',k===i));$$('.nl').forEach((e,k)=>e.classList.toggle('on',k===i));
 cur=i;if(ON())try{history.replaceState(null,'','#'+NM[i])}catch(e){}
 setTimeout(()=>lock=false,now?0:1150)}
let lastW=0;
addEventListener('wheel',e=>{if(!ON())return;const n=Date.now(),g=n-lastW;lastW=n;if(lock||(g<150&&Math.abs(e.deltaY)<40)||Math.abs(e.deltaY)<6)return;go(cur+(e.deltaY>0?1:-1))},{passive:true});
addEventListener('keydown',e=>{if(!ON())return;const k=e.key;if(['ArrowDown','PageDown'].includes(k)||(k===' '&&e.target===document.body)){e.preventDefault();go(cur+1)}else if(['ArrowUp','PageUp'].includes(k)){e.preventDefault();go(cur-1)}else if(k==='Home')go(0);else if(k==='End')go(3)});
let ty=0;addEventListener('touchstart',e=>ty=e.touches[0].clientY,{passive:true});addEventListener('touchend',e=>{if(!ON())return;const dy=ty-e.changedTouches[0].clientY;if(Math.abs(dy)>50)go(cur+(dy>0?1:-1))},{passive:true});
document.addEventListener('click',e=>{const g=e.target.closest('[data-go]');if(g){e.preventDefault();go(+g.dataset.go)}
 if(e.target.closest('[data-wipe]')){const w=$('#wipe');w.classList.add('go');setTimeout(()=>w.classList.remove('go'),1500)}});
/* Parallax chuột và con trỏ sáng */
let tx=0,ty2=0,mx=0,my=0,cx=innerWidth/2,cy=innerHeight/2,px=cx,py=cy;
addEventListener('pointermove',e=>{tx=e.clientX/innerWidth-.5;ty2=e.clientY/innerHeight-.5;cx=e.clientX;cy=e.clientY});
(function tick(){if(!ON()){requestAnimationFrame(tick);return}mx+=(tx-mx)*.06;my+=(ty2-my)*.06;px+=(cx-px)*.12;py+=(cy-py)*.12;
 $('#cam').style.translate=`${-mx*34}px ${-my*22}px`;$('#cur').style.transform=`translate(${px}px,${py}px)`;
 const on=$('.scene.on');if(on)$$('.px',on).forEach((e,k)=>e.style.translate=`${mx*(8+k*5)}px ${my*(6+k*3)}px`);requestAnimationFrame(tick)})();
/* Video nền */
const v=$('#v');v.addEventListener('playing',()=>v.classList.add('ok'));
if(matchMedia('(prefers-reduced-motion:reduce)').matches)v.removeAttribute('autoplay');else v.play().catch(()=>{});
/* Mở đầu */
const h0=Math.max(0,NM.indexOf(location.hash.slice(1)));
setTimeout(()=>go(h0,true),1500);setTimeout(()=>$('#load').classList.add('out'),1700);

CV.sceneName=()=>NM[Math.max(0,cur)];
})();

/* ===== Ứng dụng: Đối tượng và Phương tiện ===== */
(function(){

const $=(s,e=document)=>e.querySelector(s),esc=s=>String(s??'').replace(/[&<>"]/g,m=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;'}[m]));
const IC={search:'<circle cx="11" cy="11" r="7"/><path d="m20 20-4-4"/>',plus:'<path d="M12 5v14M5 12h14"/>',edit:'<path d="M4 20h4L19 9l-4-4L4 16z"/>',back:'<path d="M15 6l-6 6 6 6"/>',user:'<circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/>',car:'<path d="M5 16V11l2-5h10l2 5v5M3 16h18M7 19v-3m10 3v-3"/>',grid:'<path d="M4 4h7v7H4zM13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z"/>',lock:'<rect x="5" y="11" width="14" height="9" rx="2"/><path d="M8 11V8a4 4 0 0 1 8 0v3"/>',file:'<path d="M6 3h8l5 5v13H6zM14 3v5h5M9 13h7M9 17h7"/>',shield:'<path d="M12 22s8-4 8-11V5l-8-3-8 3v6c0 7 8 11 8 11z"/><path d="m9 12 2 2 4-4"/>',key:'<circle cx="8" cy="15" r="4"/><path d="m11 12 9-9m-4 4 3 3m-6-1 3 3"/>'};
const ic=n=>`<svg class="ic" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${IC[n]}</svg>`;
$('aside #n0').innerHTML=ic('file')+'Vụ việc';$('#n1').innerHTML=ic('user')+'Đối tượng';$('#n2').innerHTML=ic('car')+'Phương tiện';$('#n3').innerHTML=ic('user')+'Người dùng';$('#n4').innerHTML=ic('shield')+'Vai trò và quyền';$('#n5').innerHTML=ic('key')+'Đổi mật khẩu';$('#n6').innerHTML=ic('file')+'Nhật ký truy cập';
/* Mock data (dữ liệu giả). Trường theo ERD: subjects, vehicles, case_subjects, subject_vehicles */
const TY={INDIVIDUAL:'Cá nhân',ORGANIZATION:'Tổ chức'},TYO=Object.entries(TY),VT=['Xe máy','Ô tô','Xe tải','Xe đạp điện'],VTO=VT.map(x=>[x,x]),REL={OWNER:'Sở hữu',USER:'Sử dụng'},CR=['Người liên quan','Người đại diện','Người làm chứng'];
const sub=[],veh=[];
const statuses=['Mới','Đã phân công','Đang xử lý','Chờ duyệt','Đã duyệt','Đã đóng'];
const cases=[];
const DB={cases,sub,veh},SENS=new Set(['idn','addr','chassis','engine']),PS=5,today=new Date().toISOString().slice(0,10);
/* ===== Vụ việc: dữ liệu lấy từ backend (/api/cases), không còn localStorage ===== */
const CS={items:[],total:0,pages:1,stats:null};
function apiErr(e){if(e&&e.status===401)return;toast((e&&e.message)||'Có lỗi hệ thống, vui lòng thử lại','err')}
function upsertCase(r){const i=cases.findIndex(x=>x.id===r.id);if(i<0){cases.push({cases:[],own:[],...r});return cases[cases.length-1]}cases[i]={...cases[i],...r};return cases[i]}
async function loadCaseList(){const p=new URLSearchParams({page:P.page-1,size:PS});if(P.q.trim())p.set('q',P.q.trim());if(P.f)p.set('status',P.f);const[l,s]=await Promise.all([api('/api/cases?'+p),api('/api/cases/stats')]);CS.items=l.items.map(x=>upsertCase({...x,assignee:x.assignee||''}));CS.total=l.totalElements;CS.pages=Math.max(1,l.totalPages);CS.stats=s}
async function loadCaseDetail(id){const d=await api('/api/cases/'+id),history=await api('/api/cases/'+id+'/history').catch(()=>[]);const links=await api('/api/cases/'+id+'/links').catch(()=>null),opts=await options();return upsertCase({...d,history,links,opts,assignee:d.assignee||'',description:d.description||''})}
/* ===== Đối tượng: dữ liệu lấy từ backend (/api/subjects) ===== */
const SS={items:[],total:0,pages:1};
async function options(){if(!permission('recordsWrite'))return null;const[s,v]=await Promise.all([api('/api/subjects?size=100'),api('/api/vehicles?size=100')]);return{sub:s.items.map(x=>[x.id,x.name]),veh:v.items.map(x=>[x.id,x.plate||x.vtype+' #'+x.id])}}
const SERVER=()=>['cases','sub','veh'].includes(P.pg);
const VS={items:[],total:0,pages:1},TXT=['plate','brand','color','chassis','engine','note'],clean=d=>{TXT.forEach(k=>d[k]=d[k]||'');return d};
function upsertVeh(r){let x=veh.find(v=>v.id===r.id);if(!x){x={cases:[],subjects:[]};veh.push(x)}return Object.assign(x,r)}
async function loadVehList(){const p=new URLSearchParams({page:P.page-1,size:PS});if(P.q.trim())p.set('q',P.q.trim());if(P.f)p.set('vtype',P.f);const l=await api('/api/vehicles?'+p);VS.items=l.items.map(x=>upsertVeh(clean({...x})));VS.total=l.totalElements;VS.pages=Math.max(1,l.totalPages)}
async function loadVehDetail(id){return upsertVeh(clean(await api('/api/vehicles/'+id)))}
const LOAD=()=>({cases:[loadCaseList,loadCaseDetail],sub:[loadSubList,loadSubDetail],veh:[loadVehList,loadVehDetail]})[P.pg];
const ST=()=>({cases:CS,sub:SS,veh:VS})[P.pg];
function upsertSub(r){const i=sub.findIndex(x=>x.id===r.id);if(i<0){sub.push({cases:[],vehicles:[],own:[],...r});return sub[sub.length-1]}sub[i]={...sub[i],...r};return sub[i]}
async function loadSubList(){const p=new URLSearchParams({page:P.page-1,size:PS});if(P.q.trim())p.set('q',P.q.trim());if(P.f)p.set('type',P.f);const l=await api('/api/subjects?'+p);SS.items=l.items.map(x=>upsertSub({...x,birth:x.birth||''}));SS.total=l.totalElements;SS.pages=Math.max(1,l.totalPages)}
async function loadSubDetail(id){const d=await api('/api/subjects/'+id);return upsertSub({...d,opts:await options(),birth:d.birth||'',idn:d.idn||'',addr:d.addr||'',note:d.note||''})}
async function saveRecordApi(d,b){const url=P.pg==='sub'?'/api/subjects':'/api/vehicles';const body={...d,confirmDuplicate:F.ack};try{const res=P.id?await api(url+'/'+P.id,{method:'PUT',body}):await api(url,{method:'POST',body});if(res.id)P.id=res.id;dirty=false;F.ack=false;P.mode='detail';render();toast(res.message||'Đã lưu thay đổi')}catch(e){b.disabled=false;b.textContent='Lưu';if(e.code==='MSG-X09'){const w=$('#wn');w.hidden=false;w.textContent=e.message;F.ack=true;w.scrollIntoView({block:'center',behavior:'smooth'})}else apiErr(e)}}
async function refreshTable(){if(!SERVER()){$('#tb').innerHTML=tableV();return}const n=refreshTable.n=(refreshTable.n||0)+1;try{await LOAD()[0]()}catch(e){apiErr(e);return}if(n!==refreshTable.n)return;const tb=$('#tb');if(!tb)return;tb.innerHTML=tableV();const st=$('.case-stats');if(st)st.outerHTML=caseStats()}
async function saveCaseApi(d,b){const body={title:d.title,category:d.category,status:d.status,assignee:d.assignee,created:d.created,description:d.description,reason:d.reason};try{const res=P.id?await api('/api/cases/'+P.id,{method:'PUT',body}):await api('/api/cases',{method:'POST',body});P.id=res.id;dirty=false;F.ack=false;P.mode='detail';render();toast(res.message||'Đã lưu thay đổi')}catch(e){b.disabled=false;b.textContent='Lưu';apiErr(e)}}
const fd=v=>v?v.split('-').reverse().join('/'):'—';
/* Cấu hình từng màn hình: field = [khóa, nhãn, kiểu, bắt buộc, độ dài tối đa, lựa chọn, rộng] */
const CFG={
cases:{n:'Vụ việc',one:'hồ sơ',fk:'status',fo:[['','Mọi trạng thái'],...statuses.map(s=>[s,s])],ph:'Tìm theo mã, tiêu đề hoặc người phụ trách',sub:'Hồ sơ vụ việc và tiến độ xử lý',hit:(r,q)=>(r.code+' '+r.title+' '+r.assignee).toLowerCase().includes(q),title:r=>r.title,kind:r=>r.status,
 cols:['Mã hồ sơ','Tiêu đề','Loại vụ việc','Trạng thái','Người phụ trách'],row:r=>[`<b>${esc(r.code)}</b>`,esc(r.title),esc(r.category),`<span class="tag" data-status="${esc(r.status)}">${esc(r.status)}</span>`,esc(r.assignee)],
 groups:[{t:'Thông tin hồ sơ',f:[
  ['title','Tiêu đề hồ sơ','text',1,180,0,1],
  ['category','Loại vụ việc','text',1,80],
  ['status','Trạng thái','select',1,0,statuses.map(s=>[s,s])],
  ['assignee','Người phụ trách','text',1,100],
  ['created','Ngày tiếp nhận','date',1],
  ['description','Mô tả và nội dung','area',0,0,0,1],
  ['reason','Lý do (khi trả về hoặc mở lại hồ sơ)','area',0,0,0,1]
 ]}]},
sub:{n:'Đối tượng',one:'đối tượng',fk:'type',fo:[['','Mọi loại'],...TYO],ph:'Tìm theo tên hoặc giấy tờ định danh',sub:'Cá nhân và tổ chức liên quan đến các vụ việc',hit:(r,q)=>(r.name+' '+r.idn).toLowerCase().includes(q),title:r=>r.name,kind:r=>TY[r.type],
 cols:['Họ tên hoặc tên tổ chức','Loại','Ngày sinh hoặc thành lập','Vụ việc'],row:r=>[`<b>${esc(r.name)}</b>`,`<span class="tag">${TY[r.type]}</span>`,fd(r.birth),r.caseCount??0],
 groups:[{t:'Thông tin chung',f:[['type','Loại đối tượng','select',1,0,TYO],['name','Họ tên hoặc tên tổ chức','text',1,255,0,1],['birth','Ngày sinh hoặc ngày thành lập','date']]},{t:'Giấy tờ và địa chỉ',s:1,f:[['idn','Giấy tờ định danh','text',0,50],['addr','Địa chỉ','text',0,500,0,1]]},{t:'Ghi chú',f:[['note','Ghi chú','area',0,0,0,1]]}]},
veh:{n:'Phương tiện',one:'phương tiện',fk:'vtype',fo:[['','Mọi loại'],...VTO],ph:'Tìm theo biển số hoặc loại',sub:'Phương tiện liên quan đến các vụ việc',hit:(r,q)=>(r.plate+' '+r.vtype).toLowerCase().includes(q),title:r=>r.plate||r.vtype,kind:r=>r.vtype,
 cols:['Biển số','Loại','Nhãn hiệu','Màu','Vụ việc'],row:r=>[`<b>${esc(r.plate||'Chưa có biển số')}</b>`,esc(r.vtype),esc(r.brand||'—'),esc(r.color||'—'),r.caseCount??0],
 groups:[{t:'Thông tin chung',f:[['vtype','Loại phương tiện','select',1,0,VTO],['plate','Biển số','text',0,20],['brand','Nhãn hiệu','text',0,50],['color','Màu','text',0,30]]},{t:'Số nhận dạng',s:1,f:[['chassis','Số khung','text',0,50],['engine','Số máy','text',0,50]]},{t:'Ghi chú',f:[['note','Ghi chú','area',0,0,0,1]]}]}};
let role='Quản lý',P={pg:'sub',mode:'list',id:null,q:'',f:'',page:1},dirty=false,F={ack:false};
const ROLES=['Quản lý','Người xem'];
const permission=key=>!!(CV.currentUser&&CV.currentUser()?.permissions?.[key]);
const viewer=()=>!permission(P.pg==='cases'?'casesWrite':'recordsWrite');
const FAC=(()=>{let s='';for(let r=0;r<7;r++)for(let c=0;c<44;c++){const l=Math.random()<.16;s+=`<rect x="${c*28+6}" y="${r*24+8}" width="18" height="12" rx="1.5"${l?` class="lt" style="animation-delay:${(Math.random()*6).toFixed(1)}s"`:''}/>`}return`<svg class="fac" viewBox="0 0 1232 176" preserveAspectRatio="xMidYMid slice" aria-hidden="true">${s}</svg>`})();
const SK='<div class="sk"></div>'.repeat(5);
function toast(m,t=''){const e=$('#toast');e.textContent=m;e.className='on '+t;clearTimeout(toast.k);toast.k=setTimeout(()=>e.className='',3200)}
function modal(h){const m=document.createElement('div');m.className='md';m.innerHTML=`<div class="mb" role="dialog" aria-modal="true">${h}</div>`;$('#app').appendChild(m);requestAnimationFrame(()=>m.classList.add('on'))}
function closeM(){const m=$('.md');if(m){m.classList.remove('on');setTimeout(()=>m.remove(),220)}}
function nav(p){const pg=p.pg||P.pg,guard={cases:'casesRead',sub:'recordsRead',veh:'recordsRead',users:'usersManage',roles:'rolesManage',audit:'usersManage'}[pg];if(guard&&!permission(guard)){toast('Tài khoản của bạn không có quyền truy cập trang này','err');return}Object.assign(P,p);if(document.body.classList.contains('in-app'))try{history.replaceState(null,'','#app/'+P.pg)}catch(e){}dirty=false;F.ack=false;render();$('#main').scrollTop=0}
function crumbs(){const c=CFG[P.pg];if(!c){const title={users:'Người dùng',roles:'Vai trò và quyền',audit:'Nhật ký truy cập',password:'Đổi mật khẩu'}[P.pg];$('#cr').innerHTML=`<button class="lk" data-home>Trang chủ</button><span>›</span><b>${title}</b>`;return}const m={list:'Danh sách',detail:'Chi tiết',form:P.id?'Chỉnh sửa':'Thêm mới'}[P.mode];$('#cr').innerHTML=`<button class="lk" data-home>Trang chủ</button><span>›</span><button class="lk" data-act="list">${c.n}</button><span>›</span><b>${m}</b>`}
function band(){const c=CFG[P.pg],r=P.id&&DB[P.pg].find(x=>x.id===P.id),L=P.mode==='list',D=P.mode==='detail';
 const t=L?c.n:D?c.title(r):(P.id?'Chỉnh sửa ':'Thêm ')+c.one,s=L?c.sub:D?c.kind(r)+', liên quan '+r.cases.length+' vụ việc':'Các trường có dấu * là bắt buộc';
 const a=L?(viewer()?'':`<button class="btn" data-act="add">${ic('plus')}${P.pg==='cases'?'Tạo hồ sơ':'Thêm '+c.one}</button>`):D?`<button class="btn ghost" data-act="list">${ic('back')}Quay lại danh sách</button>${viewer()?'':`<button class="btn" data-act="edit">${ic('edit')}Chỉnh sửa</button>`}`:'';
 const chip=viewer()?`<div class="chip">${ic('lock')}Chỉ đọc, trường nhạy cảm đã che</div>`:L&&P.pg==='cases'?'':L?`<div class="chip">${ST().total} ${c.one} trong hệ thống</div>`:'';
 return`<div class="band">${FAC}<div class="band-copy"><span class="eyebrow">CASEVAULT / ${esc(c.n.toUpperCase())}</span><h1>${esc(t)}</h1><p>${esc(s)}</p></div><div class="ba">${chip}${a}</div></div>`}
const PERMISSION_LABELS=[['casesRead','Xem hồ sơ vụ việc'],['casesWrite','Tạo và sửa hồ sơ vụ việc'],['recordsRead','Xem đối tượng và phương tiện'],['recordsWrite','Tạo và sửa dữ liệu liên quan'],['sensitiveRead','Xem trường dữ liệu nhạy cảm'],['usersManage','Quản lý người dùng'],['rolesManage','Thay đổi vai trò và quyền']];
function specialBand(title,subtitle,action=''){return`<div class="band">${FAC}<div class="band-copy"><span class="eyebrow">CASEVAULT / QUẢN TRỊ</span><h1>${title}</h1><p>${subtitle}</p></div><div class="ba">${action}</div></div>`}
function usersView(list){const me=CV.currentUser()?.email;return`${specialBand('Người dùng','Tài khoản và quyền truy cập.')}<div class="wrap page"><div class="card"><div class="tw"><table><thead><tr><th>Người dùng</th><th>Email</th><th>Vai trò</th><th>Trạng thái</th></tr></thead><tbody>${list.map(u=>`<tr><td><b>${esc(u.name)}</b></td><td>${esc(u.email)}</td><td><select class="user-role" data-id="${u.id}" aria-label="Vai trò"${u.email===me?' disabled':''}>${ROLES.map(r=>`<option${r===u.role?' selected':''}>${r}</option>`).join('')}</select></td><td><button class="pb" data-act="user-active" data-id="${u.id}" data-active="${u.active}"${u.email===me?' disabled':''}>${u.active?'Đang hoạt động':'Đã khóa'}</button></td></tr>`).join('')}</tbody></table></div></div></div>`}
function rolesView(list){const p=Object.fromEntries(list.map(x=>[x.role,x.permissions]));return`${specialBand('Vai trò và quyền','Bật quyền cần thiết cho từng vai trò.')}<div class="wrap page"><div class="card"><div class="tw"><table class="permission-table"><thead><tr><th>Quyền</th>${ROLES.map(r=>`<th>${r}</th>`).join('')}</tr></thead><tbody>${PERMISSION_LABELS.map(([key,label])=>`<tr><td>${label}</td>${ROLES.map(r=>`<td><input type="checkbox" data-role-permission="${key}" data-role="${r}" aria-label="${label}: ${r}"${p[r]?.[key]?' checked':''}></td>`).join('')}</tr>`).join('')}</tbody></table></div><div class="bar"><button class="btn" data-act="save-permissions">Lưu phân quyền</button></div></div></div>`}
function auditView(l){return`${specialBand('Nhật ký truy cập','100 thao tác mới nhất.')}<div class="wrap page"><div class="card"><div class="tw"><table><thead><tr><th>Thời gian</th><th>Người dùng</th><th>Thao tác</th><th>Đối tượng</th><th>Kết quả</th></tr></thead><tbody>${l.items.map(a=>`<tr><td>${new Date(a.createdAt).toLocaleString('vi-VN')}</td><td>${esc(a.usernameAttempted||(a.userId?'#'+a.userId:'—'))}</td><td>${esc(a.action)}</td><td>${esc(a.objectType||'')} ${a.objectId??''}</td><td>${esc(a.result)}</td></tr>`).join('')}</tbody></table></div></div></div>`}
const ADMIN={users:['/api/admin/users',l=>usersView(l.items)],roles:['/api/admin/roles',rolesView],audit:['/api/admin/audit-logs?size=100',auditView]};
async function loadAdmin(m){const pg=P.pg,[url,view]=ADMIN[pg];m.innerHTML=`<div class="wrap page"><div class="card">${SK}</div></div>`;try{const d=await api(url);if(P.pg===pg)m.innerHTML=view(d)}catch(e){apiErr(e)}}
function passwordView(){return`${specialBand('Đổi mật khẩu','Xác nhận mật khẩu hiện tại trước khi cập nhật.') }<div class="wrap page"><form id="passwordForm" class="card password-form"><label class="fl">Mật khẩu hiện tại<input type="password" name="current" autocomplete="current-password" required></label><label class="fl">Mật khẩu mới<input type="password" name="next" minlength="8" autocomplete="new-password" required></label><label class="fl">Nhập lại mật khẩu mới<input type="password" name="confirm" minlength="8" autocomplete="new-password" required></label><div class="bar"><button class="btn" type="submit">Cập nhật mật khẩu</button></div></form></div>`}
function render(){document.querySelectorAll('.nv[data-p]').forEach(b=>{b.classList.toggle('on',b.dataset.p===P.pg);const guard={cases:'casesRead',sub:'recordsRead',veh:'recordsRead',users:'usersManage',roles:'rolesManage',audit:'usersManage'}[b.dataset.p];b.hidden=!!guard&&!permission(guard)});crumbs();const m=$('#main');clearTimeout(render.t);
 if(!CFG[P.pg]){if(ADMIN[P.pg])loadAdmin(m);else m.innerHTML=passwordView();return}
 if(SERVER()&&(P.mode==='list'||P.id)){const tk=render.k=(render.k||0)+1,mode=P.mode,id=P.id;
  m.innerHTML=(mode==='list'?band():'')+`<div class="wrap page"><div class="card">${SK}</div></div>`;
  (async()=>{try{await(mode==='list'?LOAD()[0]():LOAD()[1](id))}catch(e){if(tk!==render.k)return;apiErr(e);
    if(mode==='list')$('.wrap',m).innerHTML='<div class="card"><p class="empty" style="padding:24px">Không tải được dữ liệu. Kiểm tra backend đang chạy rồi thử lại.</p></div>';else nav({mode:'list',id:null});return}
   if(tk!==render.k)return;
   if(mode==='form'){m.innerHTML=band()+formV();return}
   m.innerHTML=band()+'<div class="wrap page"></div>';$('.wrap',m).innerHTML=mode==='list'?listV():detailV()})();return}
 if(P.mode==='form'){m.innerHTML=band()+formV();return}
 m.innerHTML=band()+`<div class="wrap page"><div class="card">${SK}</div></div>`;
 render.t=setTimeout(()=>{$('.wrap',m).innerHTML=P.mode==='list'?listV():detailV()},420)}
function tableV(){const c=CFG[P.pg],q=P.q.trim().toLowerCase(),isC=SERVER(),SV=ST(),r=isC?{length:SV.total}:DB[P.pg].filter(x=>(!P.f||x[c.fk]===P.f)&&(!q||c.hit(x,q))),n=isC?SV.pages:Math.max(1,Math.ceil(r.length/PS));P.page=Math.min(P.page,n);
 const s=isC?SV.items:r.slice((P.page-1)*PS,P.page*PS),b=(p,l,off)=>`<button class="pb${p===P.page&&!l?' on':''}" data-act="pg" data-n="${p}"${off?' disabled':''}>${l||p}</button>`;
 let pg=b(P.page-1,'‹',P.page<2);for(let i=1;i<=n;i++)pg+=b(i);pg+=b(P.page+1,'›',P.page>=n);
 return`<div class="tw"><table><thead><tr>${c.cols.map(h=>`<th>${h}</th>`).join('')}<th></th></tr></thead><tbody>${s.map(x=>`<tr data-act="open" data-id="${x.id}" tabindex="0">${c.row(x).map(v=>`<td>${v}</td>`).join('')}<td class="go"><span>Xem chi tiết</span>${P.pg==='cases'&&!viewer()?`<button class="row-edit" data-act="edit-row" data-id="${x.id}" aria-label="Sửa hồ sơ ${esc(x.code)}">Sửa</button>`:''}</td></tr>`).join('')||`<tr><td class="empty" colspan="9">Không có dữ liệu phù hợp. Thử đổi từ khóa hoặc bộ lọc.</td></tr>`}</tbody></table></div><div class="pager"><span>${r.length} ${c.one}</span><div>${pg}</div></div>`}
function caseStats(){const s=CS.stats||{total:0,inProgress:0,pendingReview:0,closed:0};return`<section class="case-stats" aria-label="Tổng quan hồ sơ"><div><span class="stat-mark total"></span><span class="stat-label">Tổng hồ sơ</span><b>${s.total}</b></div><div><span class="stat-mark active"></span><span class="stat-label">Đang xử lý</span><b>${s.inProgress}</b></div><div><span class="stat-mark review"></span><span class="stat-label">Chờ duyệt</span><b>${s.pendingReview}</b></div><div><span class="stat-mark closed"></span><span class="stat-label">Đã đóng</span><b>${s.closed}</b></div></section>`}
function listV(){const c=CFG[P.pg];return`${P.pg==='cases'?caseStats():''}<div class="card"><div class="tool"><label class="srch">${ic('search')}<input id="q" value="${esc(P.q)}" placeholder="${c.ph}" aria-label="Tìm kiếm"></label><select id="f" aria-label="Lọc theo loại">${c.fo.map(o=>`<option value="${o[0]}"${o[0]===P.f?' selected':''}>${o[1]}</option>`).join('')}</select></div><div id="tb">${tableV()}</div></div>`}
function val(f,r){const k=f[0],v=r[k];if(!permission('sensitiveRead')&&SENS.has(k))return`<span class="msk" title="Đã che theo vai trò">${v?'••••••••':'—'}</span>`;if(f[2]==='select')return v?esc((f[5].find(o=>o[0]===v)||[0,v])[1]):'—';if(f[2]==='date')return fd(v);return esc(v)||'—'}
function related(r){const box=(h,l)=>`<section class="card sec"><h3>${h}</h3>${l.join('')||'<p class="muted">Chưa có dữ liệu.</p>'}</section>`;
 const row=(a,b,t,pg,id)=>`<div class="li${pg?' link" data-act="go" data-pg="'+pg+'" data-id="'+id+'" tabindex="0':''}"><b>${esc(a)}</b><span>${esc(b)}</span>${t?`<em class="tag" style="font-style:normal">${esc(t)}</em>`:''}</div>`;
 const unl=url=>r.opts?`<button class="pb" data-act="unlink" data-url="${url}">Gỡ</button>`:'';
 const linked=(h,list,pg,base,opts,rels)=>`<section class="card sec"><h3>${h}</h3>${list.map(x=>`<div class="li"><button class="lk" data-act="go" data-pg="${pg}" data-id="${x.id}">${esc(x.name)}</button><span>${esc(x.relation||'')}</span>${unl(base+x.id)}</div>`).join('')||'<p class="muted">Chưa có liên kết.</p>'}${r.opts?`<div class="li"><select data-pick aria-label="Chọn để gắn">${r.opts[opts].map(o=>`<option value="${o[0]}">${esc(o[1])}</option>`).join('')}</select>${rels?`<select data-rel aria-label="Quan hệ">${rels.map(o=>`<option value="${o[0]}">${o[1]}</option>`).join('')}</select>`:''}<button class="pb" data-act="link" data-url="${base}">Gắn</button></div>`:''}</section>`;
 if(P.pg==='cases'){const u='/api/cases/'+r.id;return(r.links?linked('Đối tượng liên quan',r.links.subjects,'sub',u+'/subjects/','sub',[['RELATED','Người liên quan'],['REPRESENTATIVE','Người đại diện'],['WITNESS','Người làm chứng']])+linked('Phương tiện liên quan',r.links.vehicles,'veh',u+'/vehicles/','veh'):'')+(permission('casesWrite')&&r.status!=='Đã đóng'?'<section class="card sec"><h3>Ghi chú xử lý</h3><textarea id="note" rows="3" maxlength="2000" style="width:100%"></textarea><button class="btn" data-act="add-note">Thêm ghi chú</button></section>':'')+box('Lịch sử xử lý',(r.history||[]).map(h=>row(new Date(h.performedAt).toLocaleString('vi-VN'),(h.performedBy||'')+': '+(h.content||h.action),h.newStatus)))}
 const cs=box('Vụ việc liên quan',r.cases.map(k=>row(k.code,k.title,k.relation,'cases',k.id)));
 return cs+(P.pg==='sub'?linked('Phương tiện liên quan',r.vehicles.map(v=>({id:v.id,name:v.plate||v.vtype,relation:v.relation})),'veh','/api/subjects/'+r.id+'/vehicles/','veh',[['OWNER','Sở hữu'],['USER','Sử dụng']]):box('Đối tượng sở hữu hoặc sử dụng',r.subjects.map(o=>row(o.name,TY[o.type],o.relation,'sub',o.id))))}
function detailV(){const c=CFG[P.pg],r=DB[P.pg].find(x=>x.id===P.id);return`<div class="cols"><div>${c.groups.map(g=>`<section class="card sec"><h3>${g.t}</h3><dl>${g.f.filter(f=>f[0]!=='reason').map(f=>`<div class="${f[6]?'w':''}"><dt>${f[1]}</dt><dd>${val(f,r)}</dd></div>`).join('')}</dl></section>`).join('')}</div><div>${related(r)}</div></div>`}
function fld(f,v){const[k,l,t,q,m,o,w]=f,id='f_'+k;const i=t==='select'?`<select id="${id}"><option value="">Chọn…</option>${o.map(x=>`<option value="${x[0]}"${x[0]===v?' selected':''}>${x[1]}</option>`).join('')}</select>`:t==='area'?`<textarea id="${id}" rows="3" maxlength="2000">${esc(v)}</textarea>`:`<input id="${id}" type="${t}" value="${esc(v)}"${m?` maxlength="${m}"`:''}>`;
 return`<div class="fl${w?' w':''}"><label for="${id}">${l}${q?'<i>*</i>':''}</label>${i}<small class="er" id="e_${k}"></small></div>`}
function formV(){const c=CFG[P.pg],r=P.id?DB[P.pg].find(x=>x.id===P.id):{};
 return`<div class="wrap page"><form id="fm" novalidate><div class="wn" id="wn" hidden></div>${c.groups.map(g=>`<section class="card sec"><h3>${g.t}</h3>${g.s?`<p class="hint">${ic('lock')}Trường nhạy cảm, vai trò không được phép sẽ thấy dạng che</p>`:''}<div class="fgrid">${g.f.map(f=>fld(f,r[f[0]]||(P.pg==='cases'&&f[0]==='created'?today:''))).join('')}</div></section>`).join('')}<div class="bar"><button type="button" class="btn ghost" data-act="cancel">Hủy</button><button type="submit" class="btn" id="sv">Lưu</button></div></form></div>`}
function save(){const c=CFG[P.pg],d={},er={};
 c.groups.forEach(g=>g.f.forEach(f=>{const v=$('#f_'+f[0]).value.trim();d[f[0]]=v;if(f[3]&&!v)er[f[0]]='Bắt buộc nhập';else if(f[4]&&v.length>f[4])er[f[0]]=`Tối đa ${f[4]} ký tự`;else if(f[2]==='date'&&v>today)er[f[0]]='Ngày không được ở tương lai'}));
 document.querySelectorAll('.er').forEach(e=>e.textContent='');document.querySelectorAll('.fl.bad').forEach(e=>e.classList.remove('bad'));
 const ks=Object.keys(er);if(ks.length){ks.forEach(k=>{$('#e_'+k).textContent=er[k];$('#f_'+k).closest('.fl').classList.add('bad')});$('#f_'+ks[0]).focus();toast('Vui lòng nhập đủ và đúng thông tin bắt buộc','err');return}
 const b=$('#sv');b.disabled=true;b.textContent='Đang lưu…';
 if(P.pg==='cases')saveCaseApi(d,b);else saveRecordApi(d,b)}
function back(){P.id&&P.mode==='form'?nav({mode:'detail'}):nav({mode:'list',id:null})}
function cancel(){dirty?modal('<h3>Hủy thay đổi?</h3><p>Các thông tin vừa nhập sẽ không được lưu.</p><div class="r"><button class="btn ghost" data-act="stay">Tiếp tục chỉnh sửa</button><button class="btn" data-act="discard">Hủy thay đổi</button></div>'):back()}
document.addEventListener('click',e=>{const t=e.target.closest('[data-p],[data-act]');if(!t)return;const d=t.dataset,a=d.act;
 if(d.p)return nav({pg:d.p,mode:'list',id:null,q:'',f:'',page:1});
 if(a==='open')nav({mode:'detail',id:+d.id});else if(a==='edit-row'&&!viewer())nav({mode:'form',id:+d.id});else if(a==='go')nav({pg:d.pg,mode:'detail',id:+d.id,q:'',f:'',page:1});
 else if(a==='list')nav({mode:'list',id:null});else if(a==='add'&&!viewer())nav({mode:'form',id:null});else if(a==='edit'&&!viewer())nav({mode:'form'});
 else if(a==='pg'){P.page=+d.n;refreshTable()}else if(a==='cancel')cancel();else if(a==='stay')closeM();else if(a==='discard'){closeM();back()}
 else if(a==='link'){const box=t.parentElement,id=$('[data-pick]',box)?.value,rel=$('[data-rel]',box)?.value;if(id)send(d.url+id,'PUT',rel?{relation:rel}:undefined)}
 else if(a==='unlink')send(d.url,'DELETE');
 else if(a==='add-note'){const v=$('#note').value.trim();if(v)send('/api/cases/'+P.id+'/notes','POST',{content:v});else toast('Vui lòng nhập ghi chú','err')}
 else if(a==='user-active')send(`/api/admin/users/${d.id}/${d.active==='true'?'lock':'unlock'}`,'POST');
 else if(a==='save-permissions'){const p={};document.querySelectorAll('[data-role-permission]').forEach(i=>(p[i.dataset.role]??={})[i.dataset.rolePermission]=i.checked);send('/api/admin/roles','PUT',p)}});
function send(url,method,body){api(url,{method,body}).then(r=>toast(r?.message||'Đã cập nhật')).catch(apiErr).finally(render)}
document.addEventListener('keydown',e=>{if(e.key==='Enter'&&e.target.matches('tr[data-act],.li.link'))e.target.click();if(e.key==='Escape')closeM()});
document.addEventListener('input',e=>{const i=e.target.id||'';if(i==='q'){P.q=e.target.value;P.page=1;if(SERVER()){clearTimeout(refreshTable.t);refreshTable.t=setTimeout(refreshTable,300)}else $('#tb').innerHTML=tableV()}
 else if(i.startsWith('f_')){dirty=true;F.ack=false;e.target.closest('.fl').classList.remove('bad');$('#e_'+i.slice(2)).textContent='';$('#wn').hidden=true}});
document.addEventListener('change',e=>{if(e.target.id==='f'){P.f=e.target.value;P.page=1;refreshTable()}
 else if(e.target.matches('.user-role')){send(`/api/admin/users/${e.target.dataset.id}/role`,'PUT',{role:e.target.value})}});
document.addEventListener('submit',e=>{if(e.target.id==='passwordForm'){e.preventDefault();const data=new FormData(e.target),next=data.get('next');if(next!==data.get('confirm')){toast('Mật khẩu mới nhập lại chưa khớp','err');return}const form=e.target;api('/api/account/password',{method:'POST',body:{current:data.get('current'),next,confirm:data.get('confirm')}}).then(r=>{form.reset();toast((r&&r.message)||'Đã đổi mật khẩu')}).catch(apiErr)}else if(e.target.id==='fm'){e.preventDefault();save()}});

CV.applyRole=name=>{role=name;render()};
CV.openApp=pg=>nav({pg:['cases','sub','veh','users','roles','audit','password'].includes(pg)?pg:'cases',mode:'list',id:null,q:'',f:'',page:1});
})();

/* ===== Đăng nhập và đăng ký (prototype cục bộ) ===== */
(function(){
 const $=s=>document.querySelector(s),ACCOUNTS='cv.accounts.v1',SESSION='cv.session.v1';
 const DEMO=[
  {email:'quanly@casevault.vn',password:'CaseVault2026!',name:'Nguyễn Văn An',role:'Quản lý'},
  {email:'xem@casevault.vn',password:'CaseVault2026!',name:'Trần Minh Hà',role:'Người xem'}
 ];
 const stored=()=>{try{const a=JSON.parse(localStorage.getItem(ACCOUNTS)||'[]');return Array.isArray(a)?a:[]}catch{return[]}};
 const accounts=()=>{const saved=stored();return[...DEMO.map(d=>({...d,...saved.find(a=>a.email===d.email)})),...saved.filter(a=>!DEMO.some(d=>d.email===a.email))]};
 const message=(text,error=false)=>{const e=$('#authMessage');e.textContent=text;e.classList.toggle('error',error)};
 function mode(name){document.querySelectorAll('[data-auth-mode]').forEach(b=>{const on=b.dataset.authMode===name;b.classList.toggle('on',on);b.setAttribute('aria-selected',String(on))});document.querySelectorAll('[data-auth-form]').forEach(f=>f.hidden=f.dataset.authForm!==name);$('#authTitle').textContent=name==='login'?'Đăng nhập':'Tạo tài khoản';$('#authDesc').textContent=name==='login'?'Chọn tài khoản mẫu hoặc nhập thông tin của bạn.':'Đăng ký tài khoản mới với vai trò Người xem.';message('')}
 function fillDemo(){const email=$('#demoAccount').value,a=DEMO.find(x=>x.email===email);if(a){$('#loginEmail').value=a.email;$('#loginPassword').value=a.password}}
 fillDemo();
 document.addEventListener('click',e=>{const b=e.target.closest('[data-auth-mode]');if(b)mode(b.dataset.authMode)});
 $('#demoAccount').addEventListener('change',fillDemo);
 const netErr=err=>err&&err.status?err.message:'Không kết nối được máy chủ. Hãy kiểm tra backend đã chạy chưa.';
 $('#loginForm').addEventListener('submit',async e=>{e.preventDefault();const email=$('#loginEmail').value.trim().toLowerCase(),password=$('#loginPassword').value,btn=e.target.querySelector('button[type=submit]');if(btn)btn.disabled=true;message('Đang đăng nhập…');
  try{const me=await api('/api/auth/login',{method:'POST',body:{email,password}});const user={email:me.email,name:me.name,role:me.role,permissions:me.permissions};sessionStorage.setItem(SESSION,JSON.stringify(user));message('');window.dispatchEvent(new CustomEvent('cv-authenticated',{detail:user}))}
  catch(err){message(netErr(err),true)}finally{if(btn)btn.disabled=false}});
 $('#registerForm').addEventListener('submit',async e=>{e.preventDefault();const name=$('#registerName').value.trim(),email=$('#registerEmail').value.trim().toLowerCase(),password=$('#registerPassword').value,confirm=$('#registerConfirm').value;
  try{const r=await api('/api/auth/register',{method:'POST',body:{name,email,password,confirm}});mode('login');$('#loginEmail').value=email;$('#loginPassword').value='';message((r&&r.message)||'Đăng ký thành công. Hãy đăng nhập bằng mật khẩu vừa tạo.')}
  catch(err){message(netErr(err),true)}});
 CV.currentUser=()=>{try{return JSON.parse(sessionStorage.getItem(SESSION)||'null')}catch{return null}};
 CV.clearSession=()=>sessionStorage.removeItem(SESSION);
 CV.logout=()=>{sessionStorage.removeItem(SESSION);api('/api/auth/logout',{method:'POST'}).catch(()=>{})};
 CV.listUsers=()=>accounts().map(({password,...u})=>({...u,active:u.active!==false}));
 CV.updateUser=(email,updates)=>{const all=stored();let item=all.find(a=>a.email===email);if(!item){const demo=DEMO.find(a=>a.email===email);if(!demo)return false;item={...demo};all.push(item)}Object.assign(item,updates);localStorage.setItem(ACCOUNTS,JSON.stringify(all));return true};
 CV.changePassword=(email,current,next)=>{const account=accounts().find(a=>a.email===email);return !!account&&account.password===current&&CV.updateUser(email,{password:next})};
 CV.setAuthUser=user=>{const initials=user.name.trim().split(/\s+/).slice(-2).map(x=>x[0]).join('').toUpperCase();$('#currentUser').textContent=user.name;$('#currentRole').textContent=user.role;$('.av').textContent=initials;CV.applyRole(user.role)};
})();

/* ===== Điều hướng giữa Trang chủ và Ứng dụng ===== */
(function(){
 const B=document.body,L=document.getElementById('landing'),A=document.getElementById('app'),AUTH=document.getElementById('auth'),W=document.getElementById('wipe');let pendingPg='cases';
 function view(app,pg,swap){
  if(app&&!CV.currentUser()){pendingPg=pg||'sub';B.classList.remove('in-app');B.classList.add('in-auth');L.hidden=true;A.hidden=true;AUTH.hidden=false;return}
  AUTH.hidden=true;B.classList.remove('in-auth');B.classList.toggle('in-app',app);L.hidden=app;A.hidden=!app;
  if(app){CV.setAuthUser(CV.currentUser());CV.openApp(pg)}
  else if(swap)try{history.replaceState(null,'','#'+CV.sceneName())}catch(e){}
 }
 function swap(app,pg){
  W.classList.add('go');
  setTimeout(()=>view(app,pg,true),750);
  setTimeout(()=>W.classList.remove('go'),1500);
 }
 document.addEventListener('click',e=>{
  const a=e.target.closest('[data-app]'),h=e.target.closest('[data-home]');
  if(a){e.preventDefault();swap(true,a.dataset.app)}
  else if(h){e.preventDefault();swap(false)}
  else if(e.target.closest('#logout')){CV.logout();swap(false)}
 });
 addEventListener('cv-authenticated',()=>swap(true,pendingPg));
 function route(){const p=location.hash.slice(1).split('/');view(p[0]==='app',p[1],false)}
 addEventListener('hashchange',route);
 addEventListener('cv-unauthorized',()=>{if(!CV.currentUser())return;CV.clearSession();pendingPg='cases';view(true,'cases')});
 route();
 /* Kiểm tra phiên còn hiệu lực khi mở lại trang; làm mới quyền từ máy chủ */
 if(CV.currentUser())api('/api/auth/me').then(me=>{if(CV.currentUser())sessionStorage.setItem('cv.session.v1',JSON.stringify({email:me.email,name:me.name,role:me.role,permissions:me.permissions}))}).catch(e=>{if(e&&e.status===401)window.dispatchEvent(new Event('cv-unauthorized'))});
})();
