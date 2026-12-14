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
$('aside #n0').innerHTML=ic('file')+'Vụ việc';$('#n1').innerHTML=ic('user')+'Đối tượng';$('#n2').innerHTML=ic('car')+'Phương tiện';$('#n3').innerHTML=ic('user')+'Người dùng';$('#n4').innerHTML=ic('shield')+'Vai trò và quyền';$('#n5').innerHTML=ic('key')+'Đổi mật khẩu';
/* Mock data (dữ liệu giả). Trường theo ERD: subjects, vehicles, case_subjects, subject_vehicles */
const TY={INDIVIDUAL:'Cá nhân',ORGANIZATION:'Tổ chức'},TYO=Object.entries(TY),VT=['Xe máy','Ô tô','Xe tải','Xe đạp điện'],VTO=VT.map(x=>[x,x]),REL={OWNER:'Sở hữu',USER:'Sử dụng'},CR=['Người liên quan','Người đại diện','Người làm chứng'];
const CT={'00001':'Tranh chấp hợp đồng thuê kho','00002':'Báo mất giấy tờ xe','00003':'Khiếu nại chất lượng lô hàng','00004':'Vi phạm quy định lưu kho','00005':'Sự cố mất tài sản văn phòng','00006':'Đối chiếu hồ sơ nhập khẩu','00007':'Kiểm tra giấy phép vận chuyển','00008':'Tiếp nhận phản ánh từ khách hàng'};
const S=[['INDIVIDUAL','Nguyễn Văn Hưng','1985-03-12','079085001234','12 Lê Lợi, Quận 1, TP.HCM','',[['00001',0],['00007',1]]],['INDIVIDUAL','Trần Thị Mai','1990-07-25','001190004567','45 Nguyễn Trãi, Quận 5, TP.HCM','Liên hệ qua số điện thoại cơ quan',[['00001',2]]],['ORGANIZATION','Công ty TNHH Vận tải Đại Phát','2012-05-02','0312345678','88 Xa lộ Hà Nội, TP. Thủ Đức','',[['00003',1],['00004',0]]],['INDIVIDUAL','Lê Quốc Bảo','1978-11-03','048078002345','7 Hùng Vương, Đà Nẵng','',[['00002',0]]],['INDIVIDUAL','Phạm Thanh Tùng','1995-01-30','079095003456','21 Cách Mạng Tháng 8, Quận 3, TP.HCM','',[['00005',0]]],['ORGANIZATION','Công ty CP Kho vận Sao Việt','2008-09-15','0301234567','15 Tôn Đức Thắng, Quận 1, TP.HCM','',[['00001',1],['00006',1]]],['INDIVIDUAL','Võ Minh Khoa','1982-06-18','079082004567','102 Pasteur, Quận 3, TP.HCM','',[]],['INDIVIDUAL','Đặng Thu Hà','1988-12-09','001188005678','33 Trần Phú, Hà Nội','',[['00008',0]]],['INDIVIDUAL','Hoàng Gia Phúc','1999-04-21','079099006789','9 Điện Biên Phủ, Bình Thạnh, TP.HCM','',[['00007',2]]],['ORGANIZATION','Công ty TNHH Thương mại Minh Long','2015-02-11','','235 Nguyễn Văn Cừ, Quận 5, TP.HCM','',[]]];
const V=[['Ô tô','51A-123.45','Toyota','Trắng','RL4BA0C0000012345','1NZ0123456','',[['00001']],[[1,'OWNER']]],['Xe máy','59X1-678.90','Honda','Đỏ','RLHJF1234567890','JF5612345','Có vết xước bên phải',[['00002']],[[4,'OWNER']]],['Xe tải','51C-456.78','Hyundai','Xanh','KMFWB2LSAHU123456','D4DB9876543','',[['00003'],['00004']],[[3,'OWNER'],[2,'USER']]],['Xe máy','30F-111.22','Yamaha','Đen','RLCUG1234567','G3E1234567','',[['00005']],[[5,'USER']]],['Ô tô','51H-999.88','Kia','Bạc','RNKMC1234567890','G4LA123456','',[['00007']],[[6,'OWNER'],[9,'USER']]],['Xe tải','29C-333.44','Isuzu','Trắng','JAAN1R5E123456','4JJ1123456','',[['00006']],[[6,'OWNER']]],['Xe đạp điện','','VinFast','Xanh','','','Chưa có biển số',[],[[8,'OWNER']]],['Xe máy','43B1-222.33','Honda','Xám','RLHJA7654321','JA3987654','',[['00008']],[[8,'USER']]],['Ô tô','51F-246.80','Mazda','Đen','JM7BP1234567890','PE1234567','',[['00001'],['00007']],[[1,'USER']]],['Xe máy','59P1-135.79','SYM','Trắng','RFVSA1234567','SA1234567','',[],[]]];
const sub=S.map((r,i)=>({id:i+1,type:r[0],name:r[1],birth:r[2],idn:r[3],addr:r[4],note:r[5],cases:r[6],own:[]}));
const veh=V.map((r,i)=>({id:i+1,vtype:r[0],plate:r[1],brand:r[2],color:r[3],chassis:r[4],engine:r[5],note:r[6],cases:r[7],own:r[8]}));
const statuses=['Mới','Đã phân công','Đang xử lý','Chờ duyệt','Đã duyệt','Đã đóng'];
const cases=[];
const DB={cases,sub,veh},SENS=new Set(['idn','addr','chassis','engine']),PS=5,today=new Date().toISOString().slice(0,10);
/* ===== Vụ việc: dữ liệu lấy từ backend (/api/cases), không còn localStorage ===== */
const CS={items:[],total:0,pages:1,stats:null};
function apiErr(e){if(e&&e.status===401)return;toast((e&&e.message)||'Có lỗi hệ thống, vui lòng thử lại','err')}
function upsertCase(r){const i=cases.findIndex(x=>x.id===r.id);if(i<0){cases.push({cases:[],own:[],...r});return cases[cases.length-1]}cases[i]={...cases[i],...r};return cases[i]}
async function loadCaseList(){const p=new URLSearchParams({page:P.page-1,size:PS});if(P.q.trim())p.set('q',P.q.trim());if(P.f)p.set('status',P.f);const[l,s]=await Promise.all([api('/api/cases?'+p),api('/api/cases/stats')]);CS.items=l.items.map(x=>upsertCase({...x,assignee:x.assignee||''}));CS.total=l.totalElements;CS.pages=Math.max(1,l.totalPages);CS.stats=s}
async function loadCaseDetail(id){const d=await api('/api/cases/'+id);return upsertCase({...d,assignee:d.assignee||'',description:d.description||''})}
async function refreshTable(){if(P.pg!=='cases'){$('#tb').innerHTML=tableV();return}const n=refreshTable.n=(refreshTable.n||0)+1;try{await loadCaseList()}catch(e){apiErr(e);return}if(n!==refreshTable.n)return;const tb=$('#tb');if(!tb)return;tb.innerHTML=tableV();const st=$('.case-stats');if(st)st.outerHTML=caseStats()}
async function saveCaseApi(d,b){const body={title:d.title,category:d.category,status:d.status,assignee:d.assignee,created:d.created,description:d.description};try{const res=P.id?await api('/api/cases/'+P.id,{method:'PUT',body}):await api('/api/cases',{method:'POST',body});P.id=res.id;dirty=false;F.ack=false;P.mode='detail';render();toast(res.message||'Đã lưu thay đổi')}catch(e){b.disabled=false;b.textContent='Lưu';apiErr(e)}}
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
  ['description','Mô tả và nội dung','area',0,0,0,1]
 ]}]},
sub:{n:'Đối tượng',one:'đối tượng',fk:'type',fo:[['','Mọi loại'],...TYO],ph:'Tìm theo tên hoặc giấy tờ định danh',sub:'Cá nhân và tổ chức liên quan đến các vụ việc',hit:(r,q)=>(r.name+' '+r.idn).toLowerCase().includes(q),title:r=>r.name,kind:r=>TY[r.type],
 cols:['Họ tên hoặc tên tổ chức','Loại','Ngày sinh hoặc thành lập','Vụ việc'],row:r=>[`<b>${esc(r.name)}</b>`,`<span class="tag">${TY[r.type]}</span>`,fd(r.birth),r.cases.length],
 groups:[{t:'Thông tin chung',f:[['type','Loại đối tượng','select',1,0,TYO],['name','Họ tên hoặc tên tổ chức','text',1,255,0,1],['birth','Ngày sinh hoặc ngày thành lập','date']]},{t:'Giấy tờ và địa chỉ',s:1,f:[['idn','Giấy tờ định danh','text',0,50],['addr','Địa chỉ','text',0,500,0,1]]},{t:'Ghi chú',f:[['note','Ghi chú','area',0,0,0,1]]}]},
veh:{n:'Phương tiện',one:'phương tiện',fk:'vtype',fo:[['','Mọi loại'],...VTO],ph:'Tìm theo biển số hoặc loại',sub:'Phương tiện liên quan đến các vụ việc',hit:(r,q)=>(r.plate+' '+r.vtype).toLowerCase().includes(q),title:r=>r.plate||r.vtype,kind:r=>r.vtype,
 cols:['Biển số','Loại','Nhãn hiệu','Màu','Vụ việc'],row:r=>[`<b>${esc(r.plate||'Chưa có biển số')}</b>`,esc(r.vtype),esc(r.brand||'—'),esc(r.color||'—'),r.cases.length],
 groups:[{t:'Thông tin chung',f:[['vtype','Loại phương tiện','select',1,0,VTO],['plate','Biển số','text',0,20],['brand','Nhãn hiệu','text',0,50],['color','Màu','text',0,30]]},{t:'Số nhận dạng',s:1,f:[['chassis','Số khung','text',0,50],['engine','Số máy','text',0,50]]},{t:'Ghi chú',f:[['note','Ghi chú','area',0,0,0,1]]}]}};
let role='Quản lý',P={pg:'sub',mode:'list',id:null,q:'',f:'',page:1},dirty=false,F={ack:false};
const POLICY_KEY='cv.rolePolicies.v1',DEFAULT_POLICY={
 'Quản lý':{casesRead:true,casesWrite:true,recordsRead:true,recordsWrite:true,sensitiveRead:true,usersManage:true,rolesManage:true},
 'Người xem':{casesRead:true,casesWrite:false,recordsRead:true,recordsWrite:false,sensitiveRead:false,usersManage:false,rolesManage:false}
};
function policies(){try{const saved=JSON.parse(localStorage.getItem(POLICY_KEY)||'{}');return Object.fromEntries(Object.keys(DEFAULT_POLICY).map(r=>[r,{...DEFAULT_POLICY[r],...(saved[r]||{})}]))}catch{return JSON.parse(JSON.stringify(DEFAULT_POLICY))}}
const permission=(key,who)=>{if(who===undefined){const u=CV.currentUser&&CV.currentUser();if(u&&u.permissions)return !!u.permissions[key]}return !!(policies()[who||role]||{})[key]};
const viewer=()=>!permission(P.pg==='cases'?'casesWrite':'recordsWrite');
const FAC=(()=>{let s='';for(let r=0;r<7;r++)for(let c=0;c<44;c++){const l=Math.random()<.16;s+=`<rect x="${c*28+6}" y="${r*24+8}" width="18" height="12" rx="1.5"${l?` class="lt" style="animation-delay:${(Math.random()*6).toFixed(1)}s"`:''}/>`}return`<svg class="fac" viewBox="0 0 1232 176" preserveAspectRatio="xMidYMid slice" aria-hidden="true">${s}</svg>`})();
const SK='<div class="sk"></div>'.repeat(5);
function toast(m,t=''){const e=$('#toast');e.textContent=m;e.className='on '+t;clearTimeout(toast.k);toast.k=setTimeout(()=>e.className='',3200)}
function modal(h){const m=document.createElement('div');m.className='md';m.innerHTML=`<div class="mb" role="dialog" aria-modal="true">${h}</div>`;$('#app').appendChild(m);requestAnimationFrame(()=>m.classList.add('on'))}
function closeM(){const m=$('.md');if(m){m.classList.remove('on');setTimeout(()=>m.remove(),220)}}
function nav(p){const pg=p.pg||P.pg,guard={cases:'casesRead',sub:'recordsRead',veh:'recordsRead',users:'usersManage',roles:'rolesManage'}[pg];if(guard&&!permission(guard)){toast('Tài khoản của bạn không có quyền truy cập trang này','err');return}Object.assign(P,p);if(document.body.classList.contains('in-app'))try{history.replaceState(null,'','#app/'+P.pg)}catch(e){}dirty=false;F.ack=false;render();$('#main').scrollTop=0}
function crumbs(){const c=CFG[P.pg];if(!c){const title={users:'Người dùng',roles:'Vai trò và quyền',password:'Đổi mật khẩu'}[P.pg];$('#cr').innerHTML=`<button class="lk" data-home>Trang chủ</button><span>›</span><b>${title}</b>`;return}const m={list:'Danh sách',detail:'Chi tiết',form:P.id?'Chỉnh sửa':'Thêm mới'}[P.mode];$('#cr').innerHTML=`<button class="lk" data-home>Trang chủ</button><span>›</span><button class="lk" data-act="list">${c.n}</button><span>›</span><b>${m}</b>`}
function band(){const c=CFG[P.pg],r=P.id&&DB[P.pg].find(x=>x.id===P.id),L=P.mode==='list',D=P.mode==='detail';
 const t=L?c.n:D?c.title(r):(P.id?'Chỉnh sửa ':'Thêm ')+c.one,s=L?c.sub:D?c.kind(r)+', liên quan '+r.cases.length+' vụ việc':'Các trường có dấu * là bắt buộc';
 const a=L?(viewer()?'':`<button class="btn" data-act="add">${ic('plus')}${P.pg==='cases'?'Tạo hồ sơ':'Thêm '+c.one}</button>`):D?`<button class="btn ghost" data-act="list">${ic('back')}Quay lại danh sách</button>${viewer()?'':`<button class="btn" data-act="edit">${ic('edit')}Chỉnh sửa</button>`}`:'';
 const chip=viewer()?`<div class="chip">${ic('lock')}Chỉ đọc, trường nhạy cảm đã che</div>`:L&&P.pg==='cases'?'':L?`<div class="chip">${DB[P.pg].length} ${c.one} trong hệ thống</div>`:'';
 return`<div class="band">${FAC}<div class="band-copy"><span class="eyebrow">CASEVAULT / ${esc(c.n.toUpperCase())}</span><h1>${esc(t)}</h1><p>${esc(s)}</p></div><div class="ba">${chip}${a}</div></div>`}
const PERMISSION_LABELS=[['casesRead','Xem hồ sơ vụ việc'],['casesWrite','Tạo và sửa hồ sơ vụ việc'],['recordsRead','Xem đối tượng và phương tiện'],['recordsWrite','Tạo và sửa dữ liệu liên quan'],['sensitiveRead','Xem trường dữ liệu nhạy cảm'],['usersManage','Quản lý người dùng'],['rolesManage','Thay đổi vai trò và quyền']];
function specialBand(title,subtitle,action=''){return`<div class="band">${FAC}<div class="band-copy"><span class="eyebrow">CASEVAULT / QUẢN TRỊ</span><h1>${title}</h1><p>${subtitle}</p></div><div class="ba">${action}</div></div>`}
function usersView(){const list=CV.listUsers(),me=CV.currentUser()?.email;return`${specialBand('Người dùng','Tài khoản đăng ký và quyền truy cập hiện tại.')}<div class="wrap page"><div class="card"><div class="tool"><span>${list.length} tài khoản</span><span class="muted">Tạo tài khoản mới từ màn hình Đăng ký.</span></div><div class="tw"><table><thead><tr><th>Người dùng</th><th>Email</th><th>Vai trò</th><th>Trạng thái</th></tr></thead><tbody>${list.map(u=>`<tr><td><b>${esc(u.name)}</b></td><td>${esc(u.email)}</td><td><select class="user-role" data-email="${esc(u.email)}" aria-label="Vai trò của ${esc(u.name)}"${u.email===me?' disabled':''}>${Object.keys(DEFAULT_POLICY).map(r=>`<option${r===u.role?' selected':''}>${r}</option>`).join('')}</select></td><td><button class="pb" data-act="user-active" data-email="${esc(u.email)}" data-active="${u.active?'true':'false'}"${u.email===me?' disabled':''}>${u.active?'Đang hoạt động':'Đã khóa'}</button></td></tr>`).join('')||'<tr><td class="empty" colspan="4">Chưa có tài khoản.</td></tr>'}</tbody></table></div></div></div>`}
function rolesView(){const p=policies();return`${specialBand('Vai trò và quyền','Bật quyền cần thiết cho từng vai trò.') }<div class="wrap page"><div class="card"><div class="tw"><table class="permission-table"><thead><tr><th>Quyền</th>${Object.keys(DEFAULT_POLICY).map(r=>`<th>${r}</th>`).join('')}</tr></thead><tbody>${PERMISSION_LABELS.map(([key,label])=>`<tr><td>${label}</td>${Object.keys(DEFAULT_POLICY).map(r=>`<td><input type="checkbox" data-role-permission="${key}" data-role="${r}" aria-label="${label}: ${r}"${p[r][key]?' checked':''}></td>`).join('')}</tr>`).join('')}</tbody></table></div><div class="bar"><button class="btn" data-act="save-permissions">Lưu phân quyền</button></div></div></div>`}
function passwordView(){return`${specialBand('Đổi mật khẩu','Xác nhận mật khẩu hiện tại trước khi cập nhật.') }<div class="wrap page"><form id="passwordForm" class="card password-form"><label class="fl">Mật khẩu hiện tại<input type="password" name="current" autocomplete="current-password" required></label><label class="fl">Mật khẩu mới<input type="password" name="next" minlength="8" autocomplete="new-password" required></label><label class="fl">Nhập lại mật khẩu mới<input type="password" name="confirm" minlength="8" autocomplete="new-password" required></label><div class="bar"><button class="btn" type="submit">Cập nhật mật khẩu</button></div></form></div>`}
function render(){document.querySelectorAll('.nv[data-p]').forEach(b=>{b.classList.toggle('on',b.dataset.p===P.pg);const guard={cases:'casesRead',sub:'recordsRead',veh:'recordsRead',users:'usersManage',roles:'rolesManage'}[b.dataset.p];b.hidden=!!guard&&!permission(guard)});crumbs();const m=$('#main');clearTimeout(render.t);
 if(!CFG[P.pg]){m.innerHTML=P.pg==='users'?usersView():P.pg==='roles'?rolesView():passwordView();return}
 if(P.pg==='cases'&&(P.mode==='list'||P.id)){const tk=render.k=(render.k||0)+1,mode=P.mode,id=P.id;
  m.innerHTML=(mode==='list'?band():'')+`<div class="wrap page"><div class="card">${SK}</div></div>`;
  (async()=>{try{if(mode==='list')await loadCaseList();else await loadCaseDetail(id)}catch(e){if(tk!==render.k)return;apiErr(e);
    if(mode==='list')$('.wrap',m).innerHTML='<div class="card"><p class="empty" style="padding:24px">Không tải được dữ liệu. Kiểm tra backend đang chạy rồi thử lại.</p></div>';else nav({mode:'list',id:null});return}
   if(tk!==render.k)return;
   if(mode==='form'){m.innerHTML=band()+formV();return}
   m.innerHTML=band()+'<div class="wrap page"></div>';$('.wrap',m).innerHTML=mode==='list'?listV():detailV()})();return}
 if(P.mode==='form'){m.innerHTML=band()+formV();return}
 m.innerHTML=band()+`<div class="wrap page"><div class="card">${SK}</div></div>`;
 render.t=setTimeout(()=>{$('.wrap',m).innerHTML=P.mode==='list'?listV():detailV()},420)}
function tableV(){const c=CFG[P.pg],q=P.q.trim().toLowerCase(),isC=P.pg==='cases',r=isC?{length:CS.total}:DB[P.pg].filter(x=>(!P.f||x[c.fk]===P.f)&&(!q||c.hit(x,q))),n=isC?CS.pages:Math.max(1,Math.ceil(r.length/PS));P.page=Math.min(P.page,n);
 const s=isC?CS.items:r.slice((P.page-1)*PS,P.page*PS),b=(p,l,off)=>`<button class="pb${p===P.page&&!l?' on':''}" data-act="pg" data-n="${p}"${off?' disabled':''}>${l||p}</button>`;
 let pg=b(P.page-1,'‹',P.page<2);for(let i=1;i<=n;i++)pg+=b(i);pg+=b(P.page+1,'›',P.page>=n);
 return`<div class="tw"><table><thead><tr>${c.cols.map(h=>`<th>${h}</th>`).join('')}<th></th></tr></thead><tbody>${s.map(x=>`<tr data-act="open" data-id="${x.id}" tabindex="0">${c.row(x).map(v=>`<td>${v}</td>`).join('')}<td class="go"><span>Xem chi tiết</span>${P.pg==='cases'&&!viewer()?`<button class="row-edit" data-act="edit-row" data-id="${x.id}" aria-label="Sửa hồ sơ ${esc(x.code)}">Sửa</button>`:''}</td></tr>`).join('')||`<tr><td class="empty" colspan="9">Không có dữ liệu phù hợp. Thử đổi từ khóa hoặc bộ lọc.</td></tr>`}</tbody></table></div><div class="pager"><span>${r.length} ${c.one}</span><div>${pg}</div></div>`}
function caseStats(){const s=CS.stats||{total:0,inProgress:0,pendingReview:0,closed:0};return`<section class="case-stats" aria-label="Tổng quan hồ sơ"><div><span class="stat-mark total"></span><span class="stat-label">Tổng hồ sơ</span><b>${s.total}</b></div><div><span class="stat-mark active"></span><span class="stat-label">Đang xử lý</span><b>${s.inProgress}</b></div><div><span class="stat-mark review"></span><span class="stat-label">Chờ duyệt</span><b>${s.pendingReview}</b></div><div><span class="stat-mark closed"></span><span class="stat-label">Đã đóng</span><b>${s.closed}</b></div></section>`}
function listV(){const c=CFG[P.pg];return`${P.pg==='cases'?caseStats():''}<div class="card"><div class="tool"><label class="srch">${ic('search')}<input id="q" value="${esc(P.q)}" placeholder="${c.ph}" aria-label="Tìm kiếm"></label><select id="f" aria-label="Lọc theo loại">${c.fo.map(o=>`<option value="${o[0]}"${o[0]===P.f?' selected':''}>${o[1]}</option>`).join('')}</select></div><div id="tb">${tableV()}</div></div>`}
function val(f,r){const k=f[0],v=r[k];if(!permission('sensitiveRead')&&SENS.has(k))return`<span class="msk" title="Đã che theo vai trò">${v?'••••••••':'—'}</span>`;if(f[2]==='select')return v?esc((f[5].find(o=>o[0]===v)||[0,v])[1]):'—';if(f[2]==='date')return fd(v);return esc(v)||'—'}
function related(r){if(P.pg==='cases')return`<section class="card sec"><h3>Tiến độ</h3><p class="muted">Trạng thái hiện tại: ${esc(r.status)}. Có thể cập nhật người phụ trách, nội dung và trạng thái bằng nút Chỉnh sửa.</p></section>`;const cs=`<section class="card sec"><h3>Vụ việc liên quan</h3>${r.cases.length?r.cases.map(k=>`<div class="li"><b>VV-2026-${k[0]}</b><span>${CT[k[0]]}</span>${k[1]!=null?`<em class="tag" style="font-style:normal">${CR[k[1]]}</em>`:''}</div>`).join(''):'<p class="muted">Chưa gắn với vụ việc nào.</p>'}</section>`;
 const it=(pg,o,rel,t,s)=>`<div class="li link" data-act="go" data-pg="${pg}" data-id="${o.id}" tabindex="0"><b>${esc(t)}</b><span>${esc(s)}</span><em class="tag" style="font-style:normal">${REL[rel]}</em></div>`;
 let l,h;if(P.pg==='sub'){h='Phương tiện liên quan';l=veh.filter(v=>v.own.some(o=>o[0]===r.id)).map(v=>it('veh',v,v.own.find(o=>o[0]===r.id)[1],v.plate||'Chưa có biển số',v.vtype))}
 else{h='Đối tượng sở hữu hoặc sử dụng';l=r.own.map(o=>it('sub',sub.find(s=>s.id===o[0]),o[1],sub.find(s=>s.id===o[0]).name,TY[sub.find(s=>s.id===o[0]).type]))}
 return cs+`<section class="card sec"><h3>${h}</h3>${l.join('')||'<p class="muted">Chưa có liên kết.</p>'}</section>`}
function detailV(){const c=CFG[P.pg],r=DB[P.pg].find(x=>x.id===P.id);return`<div class="cols"><div>${c.groups.map(g=>`<section class="card sec"><h3>${g.t}</h3><dl>${g.f.map(f=>`<div class="${f[6]?'w':''}"><dt>${f[1]}</dt><dd>${val(f,r)}</dd></div>`).join('')}</dl></section>`).join('')}</div><div>${related(r)}</div></div>`}
function fld(f,v){const[k,l,t,q,m,o,w]=f,id='f_'+k;const i=t==='select'?`<select id="${id}"><option value="">Chọn…</option>${o.map(x=>`<option value="${x[0]}"${x[0]===v?' selected':''}>${x[1]}</option>`).join('')}</select>`:t==='area'?`<textarea id="${id}" rows="3" maxlength="2000">${esc(v)}</textarea>`:`<input id="${id}" type="${t}" value="${esc(v)}"${m?` maxlength="${m}"`:''}>`;
 return`<div class="fl${w?' w':''}"><label for="${id}">${l}${q?'<i>*</i>':''}</label>${i}<small class="er" id="e_${k}"></small></div>`}
function formV(){const c=CFG[P.pg],r=P.id?DB[P.pg].find(x=>x.id===P.id):{};
 return`<div class="wrap page"><form id="fm" novalidate><div class="wn" id="wn" hidden></div>${c.groups.map(g=>`<section class="card sec"><h3>${g.t}</h3>${g.s?`<p class="hint">${ic('lock')}Trường nhạy cảm, vai trò không được phép sẽ thấy dạng che</p>`:''}<div class="fgrid">${g.f.map(f=>fld(f,r[f[0]]||(P.pg==='cases'&&f[0]==='created'?today:''))).join('')}</div></section>`).join('')}<div class="bar"><button type="button" class="btn ghost" data-act="cancel">Hủy</button><button type="submit" class="btn" id="sv">Lưu</button></div></form></div>`}
function save(){const c=CFG[P.pg],d={},er={};
 c.groups.forEach(g=>g.f.forEach(f=>{const v=$('#f_'+f[0]).value.trim();d[f[0]]=v;if(f[3]&&!v)er[f[0]]='Bắt buộc nhập';else if(f[4]&&v.length>f[4])er[f[0]]=`Tối đa ${f[4]} ký tự`;else if(f[2]==='date'&&v>today)er[f[0]]='Ngày không được ở tương lai'}));
 document.querySelectorAll('.er').forEach(e=>e.textContent='');document.querySelectorAll('.fl.bad').forEach(e=>e.classList.remove('bad'));
 const ks=Object.keys(er);if(ks.length){ks.forEach(k=>{$('#e_'+k).textContent=er[k];$('#f_'+k).closest('.fl').classList.add('bad')});$('#f_'+ks[0]).focus();toast('Vui lòng nhập đủ và đúng thông tin bắt buộc','err');return}
 const key=P.pg==='sub'?'idn':P.pg==='veh'?'plate':null,dup=key&&d[key]&&DB[P.pg].some(x=>x[key]===d[key]&&x.id!==P.id);
 if(dup&&!F.ack){const w=$('#wn');w.hidden=false;w.textContent='Đã có bản ghi tương tự, vui lòng kiểm tra trước khi lưu. Bấm Lưu một lần nữa nếu vẫn muốn tiếp tục.';F.ack=true;w.scrollIntoView({block:'center',behavior:'smooth'});return}
 const b=$('#sv');b.disabled=true;b.textContent='Đang lưu…';
 if(P.pg==='cases'){saveCaseApi(d,b);return}
 setTimeout(()=>{if(P.id)Object.assign(DB[P.pg].find(x=>x.id===P.id),d);else{const id=Math.max(0,...DB[P.pg].map(x=>Number(x.id)||0))+1,n={id,cases:[],own:[],...d};DB[P.pg].push(n);P.id=n.id}
  P.mode='detail';dirty=false;F.ack=false;render();toast('Đã lưu thay đổi')},650)}
function back(){P.id&&P.mode==='form'?nav({mode:'detail'}):nav({mode:'list',id:null})}
function cancel(){dirty?modal('<h3>Hủy thay đổi?</h3><p>Các thông tin vừa nhập sẽ không được lưu.</p><div class="r"><button class="btn ghost" data-act="stay">Tiếp tục chỉnh sửa</button><button class="btn" data-act="discard">Hủy thay đổi</button></div>'):back()}
document.addEventListener('click',e=>{const t=e.target.closest('[data-p],[data-act]');if(!t)return;const d=t.dataset,a=d.act;
 if(d.p)return nav({pg:d.p,mode:'list',id:null,q:'',f:'',page:1});
 if(a==='open')nav({mode:'detail',id:+d.id});else if(a==='edit-row'&&!viewer())nav({mode:'form',id:+d.id});else if(a==='go')nav({pg:d.pg,mode:'detail',id:+d.id,q:'',f:'',page:1});
 else if(a==='list')nav({mode:'list',id:null});else if(a==='add'&&!viewer())nav({mode:'form',id:null});else if(a==='edit'&&!viewer())nav({mode:'form'});
 else if(a==='pg'){P.page=+d.n;refreshTable()}else if(a==='cancel')cancel();else if(a==='stay')closeM();else if(a==='discard'){closeM();back()}
 else if(a==='user-active'){CV.updateUser(d.email,{active:d.active!=='true'});render();toast(d.active==='true'?'Đã khóa tài khoản':'Đã mở khóa tài khoản')}
 else if(a==='save-permissions'){const p=policies();PERMISSION_LABELS.forEach(([key])=>Object.keys(DEFAULT_POLICY).forEach(r=>{const input=$(`[data-role-permission="${key}"][data-role="${r}"]`);p[r][key]=!!input?.checked}));localStorage.setItem(POLICY_KEY,JSON.stringify(p));render();toast('Đã lưu phân quyền')}});
document.addEventListener('keydown',e=>{if(e.key==='Enter'&&e.target.matches('tr[data-act],.li.link'))e.target.click();if(e.key==='Escape')closeM()});
document.addEventListener('input',e=>{const i=e.target.id||'';if(i==='q'){P.q=e.target.value;P.page=1;if(P.pg==='cases'){clearTimeout(refreshTable.t);refreshTable.t=setTimeout(refreshTable,300)}else $('#tb').innerHTML=tableV()}
 else if(i.startsWith('f_')){dirty=true;F.ack=false;e.target.closest('.fl').classList.remove('bad');$('#e_'+i.slice(2)).textContent='';$('#wn').hidden=true}});
document.addEventListener('change',e=>{if(e.target.id==='f'){P.f=e.target.value;P.page=1;refreshTable()}
 else if(e.target.matches('.user-role')){CV.updateUser(e.target.dataset.email,{role:e.target.value});render();toast('Đã cập nhật vai trò tài khoản')}});
document.addEventListener('submit',e=>{if(e.target.id==='passwordForm'){e.preventDefault();const data=new FormData(e.target),next=data.get('next');if(next!==data.get('confirm')){toast('Mật khẩu mới nhập lại chưa khớp','err');return}const form=e.target;api('/api/account/password',{method:'POST',body:{current:data.get('current'),next,confirm:data.get('confirm')}}).then(r=>{form.reset();toast((r&&r.message)||'Đã đổi mật khẩu')}).catch(apiErr)}else if(e.target.id==='fm'){e.preventDefault();save()}});
render();

CV.applyRole=name=>{role=name;render()};
CV.openApp=pg=>nav({pg:['cases','sub','veh','users','roles','password'].includes(pg)?pg:'cases',mode:'list',id:null,q:'',f:'',page:1});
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
