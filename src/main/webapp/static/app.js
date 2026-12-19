'use strict';
const $=s=>document.querySelector(s), main=$('#main'), modal=$('#modal'), nav=$('#nav');
const esc=x=>String(x??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const roles=['','系统管理员','部门负责人','普通员工'];
const paths={home:'M3 3h7v7H3z M14 3h7v7h-7z M3 14h7v7H3z M14 14h7v7h-7z',clock:'M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0M12 6v6l4 2',rows:'M4 5h16v16H4z M8 3v5M16 3v5M4 10h16M8 15h3M14 15h2',requests:'M6 3h12v18H6z M9 8h6M9 12h6M9 16h3',reports:'M3 3v18h18 M8 16v-5M13 16V5M18 16V9',people:'M14 8a4 4 0 1 1-8 0 4 4 0 1 1 8 0M3 21a7 7 0 0 1 14 0M18 5a4 4 0 0 1 0 7M18 15q4 1 4 6',dept:'M8 3h8v5H8z M12 8v5M5 16v-3h14v3M2 16h6v5H2zM16 16h6v5h-6z',rules:'M3 7h6m4 0h8M3 17h10m4 0h4M9 4h4v6H9zM13 14h4v6h-4z',news:'M3 9h6l11-5v16l-11-5H3zM6 15v5h4l-1-5',logs:'M4 5h16v14H4zM8 9l3 3-3 3M14 15h3',profile:'M16 8a4 4 0 1 1-8 0 4 4 0 0 1 8 0M4 21a8 8 0 0 1 16 0'};
const icon=k=>`<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round" stroke-linecap="round"><path d="${paths[k]}"/></svg>`;
let info,me,admin,boss,page,menus,offset=0,today,charts=[],pageNo=1,items=[],renderRow,heads,selected,filter={},timer;
const btn=(label,act,cls='')=>`<button type="button" class="${cls}" onclick="${act}">${label}</button>`;
const link=(label,act)=>btn(label,act,'link');
const tag=s=>`<span class="tag ${tone(s)}">${esc(s)}</span>`;
function tone(s){return /缺勤|驳回|失败/.test(s)?'bad':/迟到|早退|缺卡|待审批/.test(s)?'warn':/正常|通过|成功|在岗/.test(s)?'good':''}
function notify(msg,bad=false){let t=$('#toast');t.textContent=msg;t.className=bad?'fail':'';t.hidden=false;clearTimeout(timer);timer=setTimeout(()=>t.hidden=true,3500)}
async function api(path,body){
 const options=body?{method:'POST',body:body instanceof FormData?body:new URLSearchParams(body),headers:{'X-CSRF':$('meta[name=csrf]').content}}:{};
 const res=await fetch('/'+path,options);
 if(res.status===401||res.redirected){location.replace('/login');throw Error('会话过期')}
 let j=await res.json().catch(()=>({message:'请求失败，请检查文件与登录状态'}));
 if(!j.ok)throw Error(j.message);return j.data;
}
async function logout(){await api('logout',{});location.replace('/login')}
const dateText=d=>[d.getFullYear(),String(d.getMonth()+1).padStart(2,'0'),String(d.getDate()).padStart(2,'0')].join('-');
const shift=n=>{let d=new Date(today+'T12:00');d.setDate(d.getDate()+n);return dateText(d)};
const getRows=q=>api('api/rows?'+new URLSearchParams(q));
const h=m=>+(m/60).toFixed(2);
const title=(sub,buttons='')=>`<div class="title"><div><h1>${menus[page]}</h1><p>${sub}</p></div><div class="grow"></div>${buttons}</div>`;
function tick(){let str=new Date(Date.now()+offset).toLocaleTimeString('zh-CN',{hour12:false});$('time').textContent=today+'　'+str;if($('#now'))$('#now').textContent=str}
function resize(){charts.forEach(x=>x.resize())}
window.onresize=resize;
async function go(k){
 if(location.hash!=='#'+k){location.hash=k;return}
 await load()
}
async function load(){
 $('details').open=false;charts.forEach(x=>x.dispose());charts=[];filter={};pageNo=1;main.innerHTML='正在读取数据…';
 try{
  info=await api('api/info');me=info.me;admin=me.rid===1;boss=me.rid!==3;
  offset=new Date(info.now)-Date.now();today=info.now.slice(0,10);tick();
  menus={home:'工作台',clock:'考勤打卡',rows:'考勤记录',requests:boss?'申请与审批':'我的申请',reports:'统计报表',...(boss?{people:'人员管理',dept:'部门管理'}:{}),...(admin?{rules:'考勤规则'}:{}),news:'系统公告',...(admin?{logs:'操作日志'}:{}),profile:'个人中心'};
  page=location.hash.slice(1);if(!Object.hasOwn(menus,page))page='home';
  $('#avatar').innerHTML=me.avatar?`<img src="/file/${me.avatar}">`:esc(me.name.slice(-1));
  $('#crumb').textContent=menus[page];
  nav.innerHTML=Object.entries(menus).map(([k,t])=>(k==='home'?'<small>日常工作</small>':k==='people'?'<small>组织管理</small>':k==='news'?'<small>系统服务</small>':'')+btn(icon(k)+'<b>'+t+'</b>',"go('"+k+"')",k===page?'active':'')).join('');
  await ({home,clock,rows:records,requests,reports:records,people,dept,rules,news,logs,profile})[page]();
 }catch(e){main.innerHTML='<div class="box">'+esc(e.message)+'　'+btn('重新加载','load()')+'</div>';console.error(e)}
}
window.onhashchange=load;setInterval(tick,1000);
function chart(id,spec){
 const c=echarts.init($('#'+id));charts.push(c);
 c.setOption({animationDuration:420,color:['#2563eb','#14b899','#f7a928','#f06070','#8b75e9','#93a5bf'],textStyle:{fontFamily:'Microsoft YaHei'},tooltip:{},...spec});
}
function calc(rs){
 const n=key=>rs.filter(x=>x[key]).length,has=s=>rs.filter(x=>x.status.includes(s)).length;
 let due=n('expected'),actual=n('present');return {due,actual,rate:due?+(actual*100/due).toFixed(1):null,late:n('late'),early:n('early'),abs:has('缺勤'),leave:n('leave'),miss:has('缺卡'),mins:rs.reduce((a,x)=>a+x.minutes,0),off:rs.reduce((a,x)=>a+x.leave,0)}
}
function stats(list){return '<div class="stats">'+list.map(([k,n,sub,ico],i)=>`<div class="metric" style="--accent:${['#2563eb','#04a781','#e69614','#7853df'][i]}"><span>${k}</span><em>${icon(ico)}</em><b>${n}</b><small>${sub}</small></div>`).join('')+'</div>'}
function lineChart(rs){
 let days=[...new Set(rs.map(x=>x.day))].sort();
 chart('trend',{tooltip:{trigger:'axis'},grid:{left:36,right:18,bottom:30,top:25},xAxis:{type:'category',data:days.map(x=>x.slice(5)),boundaryGap:false,axisLine:{show:false},axisTick:{show:false}},yAxis:{type:'value',minInterval:1,splitLine:{lineStyle:{color:'#edf1fa'}}},series:['actual','due'].map((k,i)=>({name:i?'应到':'实到',type:'line',smooth:.28,symbolSize:7,lineStyle:{width:i?2:3,type:i?'dashed':'solid'},areaStyle:i?undefined:{color:new echarts.graphic.LinearGradient(0,0,0,1,[{offset:0,color:'#428aff55'},{offset:1,color:'#428aff05'}])},data:days.map(d=>calc(rs.filter(x=>x.day===d))[k])})),legend:{right:6,top:0}})}
function bars(rs){
 let depts=[...new Set(rs.map(x=>x.department))];
 chart('bar',{grid:{left:85,right:54,top:8,bottom:22},tooltip:{renderMode:'richText'},yAxis:{type:'category',data:depts,axisTick:{show:false}},xAxis:{max:100,axisLabel:{formatter:'{value}%'}},series:[{type:'bar',barWidth:17,itemStyle:{borderRadius:[0,6,6,0]},label:{show:true,position:'right',formatter:'{c}%'},data:depts.map(d=>calc(rs.filter(x=>x.department===d)).rate)}]})
}
const box=(t,v)=>'<section class="box"><h2>'+t+'</h2>'+v+'</section>';
const plot=(t,id)=>box(t,'<div class="chart" id="'+id+'"></div>');
function notices(){return info.notices.slice(0,3).map((x,i)=>`<div class="notice" onclick="notice(${i})"><small>${x.created.slice(5,10)}</small><h3>${x.pinned?tag('置顶')+' ':''}${esc(x.title)}</h3><p>${esc(x.body)}</p></div>`).join('')||'暂无公告'}
async function home(){
 let [rs,apps]=await Promise.all([getRows({a:shift(-6),b:today}),api('api/requests')]);
 let day=rs.filter(x=>x.day===today),v=calc(day),pending=apps.filter(x=>x.state==='待审批'&&(!boss||x.uid!==me.id)).length;
 main.innerHTML=`<div class="title"><div><h1>你好，${esc(me.name)}</h1><p>${admin?'全公司':boss?esc(me.department):'个人'}考勤概览　·　${today}　·　${info.sessions} 个在线会话</p></div><div class="grow"></div>${btn('查看申请',"go('requests')")}${btn('考勤打卡　→',"go('clock')",'primary')}</div>`+
 stats([['今日出勤率',v.rate==null?'—':v.rate+'%','应到 '+v.due+' 人','reports'],['实际到岗',v.actual,'缺勤 '+v.abs+' 人　请假 '+v.leave+' 人','people'],['迟到人数',v.late,'早退 '+v.early+' 人　缺卡 '+v.miss+' 人','clock'],['待审批',pending,boss?'请假与补卡申请':'等待处理的申请','requests']])+
 '<div class="grid">'+plot('近七天考勤趋势','trend')+plot('今日考勤状态','pie')+'</div><div class="grid">'+box('最新签到',$('#recent').innerHTML)+box('系统公告',notices())+'</div><br>'+plot('今日部门出勤率','bar');
 lineChart(rs);bars(day);
 let groups={};day.forEach(x=>{let s=['缺勤','缺卡','迟到','早退','请假','在岗','正常','待签到','休息'].find(t=>x.status.includes(t))||'其他';groups[s]=(groups[s]||0)+1});
 chart('pie',{tooltip:{trigger:'item'},legend:{orient:'vertical',right:'2%',top:'center',formatter:k=>k+'   '+groups[k]},title:{text:String(day.length),subtext:'总人数',left:'32%',top:'37%',textAlign:'center',textStyle:{fontSize:25}},series:[{type:'pie',center:['33%','50%'],radius:['58%','80%'],label:{show:false},itemStyle:{borderWidth:3,borderColor:'#fff',borderRadius:5},data:Object.entries(groups).map(([name,value])=>({name,value}))}]})
}
function table(headers,data,render){
 heads=headers;items=data;renderRow=render;pageNo=1;draw()
}
function draw(){
 let n=Math.max(1,Math.ceil(items.length/10)),start=(pageNo-1)*10;
 $('#table').innerHTML='<div class="scroll"><table><thead><tr>'+heads.split(' ').map(x=>'<th>'+x+'</th>').join('')+'</tr></thead><tbody>'+items.slice(start,start+10).map((x,i)=>'<tr>'+renderRow(x,i+start).map(c=>'<td>'+(c??'—')+'</td>').join('')+'</tr>').join('')+'</tbody></table></div>'+(items.length?'':'<div class="empty">暂无符合条件的记录</div>')+'<div class="pages"><span>共 '+items.length+' 条　'+pageNo+' / '+n+'</span>'+(pageNo>1?btn('上一页','pageNo--;draw()'):'')+(pageNo<n?btn('下一页','pageNo++;draw()'):'')+'</div>';
}
function popup(t,content){modal.innerHTML='<h2>'+esc(t)+'</h2>'+content+'<div class="line">'+btn('关闭','modal.close()')+'</div>';modal.showModal()}
function detail(i){let x=items[i];popup(x.name+' · '+x.day,'<p>'+esc(x.status)+'　'+(x.tin||'—')+' 至 '+(x.tout||'—')+'</p><p>工作 '+x.minutes+' 分钟　请假 '+x.leave+' 分钟</p><p>异常说明　'+esc(x.flag||'无')+'</p>')}
const options=(obj,v)=>Object.entries(obj).map(([k,t])=>`<option value="${esc(k)}" ${String(k)===String(v)?'selected':''}>${esc(t)}</option>`).join('');
const deps=()=>Object.fromEntries(info.departments.map(d=>[d.id,d.name]));
function search(){return (boss?'<input name="name" placeholder="姓名或账号">':'')+(admin?'<select name="dept">'+options({'':'全部部门',...deps()},'')+'</select>':'')}
function exportBtn(k){return me.canExport?btn('导出 Excel',"location.href='/excel/"+k+"?'+new URLSearchParams(filter)") :''}
async function records(){
 let report=page==='reports';
 main.innerHTML=title('按人日统计，全天请假与休息日不计应到。缺卡按已签到计实到。',exportBtn('rows'))+
 '<div class="box"><form class="toolbar" id="filter">'+search()+'<input name="a" type="date" value="'+(report?today.slice(0,8)+'01':today)+'" required>至<input name="b" type="date" value="'+today+'" required><select name="status">'+options(Object.fromEntries(['','正常','迟到','早退','缺勤','请假','缺卡','在岗','待签到','休息'].map(x=>[x,x||'全部状态'])))+'</select><button class="primary">查询</button></form><div class="toolbar">'+['今日','本周','本月'].map((x,i)=>link(x,'period('+i+')')).join('')+link('仅看本人',"queryRows(true)")+'</div><div id="summary"></div><div id="table"></div></div>';
 $('#filter').onsubmit=e=>{e.preventDefault();queryRows()};await queryRows()
}
function period(i){$('#filter').a.value=[today,shift(-((new Date(today).getDay()+6)%7)),today.slice(0,8)+'01'][i];$('#filter').b.value=today;queryRows()}
async function queryRows(mine=false){
 filter=Object.fromEntries(new FormData($('#filter')));if(mine)filter.mine=1;
 let rs=await getRows(filter),v=calc(rs);
 if(page==='reports'){
 $('#summary').innerHTML=stats([['出勤率',v.rate==null?'—':v.rate+'%','实到 '+v.actual+' / 应到 '+v.due,'reports'],['异常人次',v.late+v.early,'迟到 '+v.late+'　早退 '+v.early,'clock'],['请假小时',h(v.off),'涉及 '+v.leave+' 人日','requests'],['工作小时',h(v.mins),'缺勤 '+v.abs+'　缺卡 '+v.miss,'rows']])+'<div class="grid">'+plot('出勤变化','trend')+plot('部门出勤率','bar')+'</div><br>';charts.forEach(x=>x.dispose());charts=[];lineChart(rs);bars(rs)
 }
 table('日期 姓名 部门 签到 签退 状态 工时（h） 操作',rs,(x,i)=>[x.day,esc(x.name),esc(x.department),x.tin,x.tout,tag(x.status)+(x.flag?' ⚑':''),h(x.minutes),link('详情','detail('+i+')')+(boss&&x.tin?link('标记','mark('+i+')'):'')])
}
async function clock(){
 let start=today.slice(0,8)+'01',rs=await getRows({a:start,b:today,mine:1}),x=rs[0]||{},r=info.rules.find(x=>x.effective<=today);
 let blank=(new Date(start).getDay()+6)%7,count=new Date(+today.slice(0,4),+today.slice(5,7),0).getDate();
 main.innerHTML=title('服务器时间 · '+today+'　'+esc(me.department))+'<div class="grid" style="grid-template-columns:1fr 1.7fr">'+
 `<section class="box clock"><small>北京时间</small><strong id="now"></strong>${tag(x.status||'未签到')}<div><button class="punch" ${x.tout?'disabled':''} onclick="save('${x.tin?'out':'in'}',{})">${x.tout?'今日已完成':x.tin?'下班签退':'上班签到'}</button></div><div class="line"><div>签到　${x.tin||'—'}</div>→<div>签退　${x.tout||'—'}</div></div><p>班次 ${r.start_at.slice(0,5)} – ${r.end_at.slice(0,5)}　·　宽限 ${r.grace} 分钟</p></section>`+
 box(today.slice(0,7)+'　个人考勤日历','<div class="calendar">'+[...'一二三四五六日'].map(x=>'<span>'+x+'</span>').join('')+'<div></div>'.repeat(blank)+Array.from({length:count},(_,i)=>{let d=start.slice(0,8)+String(i+1).padStart(2,'0'),s=rs.find(x=>x.day===d)?.status||'';return `<div class="calday ${tone(s)} ${d===today?'today':''}">${i+1}<small>${s}</small></div>`}).join('')+'</div>')+'</div>';tick()
}
function field(label,name,type='text',v='',optional=false){
 let attrs=' name="'+name+'" '+(optional?'':'required');
 let control=typeof type==='object'?'<select'+attrs+'>'+options(type,v)+'</select>':type==='textarea'?'<textarea rows="3" '+attrs+'>'+esc(v)+'</textarea>':'<input type="'+type+'"'+attrs+' value="'+esc(v)+'">';
 return '<label class="'+(['textarea','file'].includes(type)?'wide':'')+'">'+label+control+'</label>'
}
function form(t,action,html,extra={}){
 modal.innerHTML='<h2>'+esc(t)+'</h2><form><div class="forms">'+html+'</div><p id="hint" class="red"></p><div class="line">'+btn('取消','modal.close()')+'<button class="primary">确认提交</button></div></form>';modal.showModal();
 modal.querySelector('form').onsubmit=async e=>{e.preventDefault();let fd=new FormData(e.target);Object.entries(extra).forEach(([k,v])=>fd.set(k,v));await save(action,fd)}
}
async function save(action,data,ask=false){
 if(ask&&!confirm('确认执行此操作？'))return;
 let b=modal.querySelector('.primary');if(b)b.disabled=true;
 try{await api('api/'+action,data);modal.close();notify(action==='in'?'上班签到成功':action==='out'?'下班签退成功':'操作成功');if(['in','out'].includes(action)){setTimeout(()=>location.reload(),500)}else await load()}
 catch(e){if(modal.open&&$('#hint'))$('#hint').textContent=e.message;else notify(e.message,true)}
 finally{if(b)b.disabled=false}
}
function mark(i){let x=items[i];form('异常标记','flag',field('说明','flag','textarea',x.flag,true),{day:x.day,id:x.uid})}
function apply(makeup){
 let kinds=makeup?['补签到','补签退']:['事假','病假','年假','其他'];
 form(makeup?'补卡申请':'请假申请','apply',field('类型','kind',Object.fromEntries(kinds.map(x=>[x,x])))+field(makeup?'补卡时间':'开始时间','begin','datetime-local',(makeup?shift(-1):shift(3))+'T09:00')+(makeup?'':field('结束时间','finish','datetime-local',shift(3)+'T18:00')+'<p id="duration"></p>')+field('原因','reason','textarea')+(makeup?'':field('证明材料 · PNG、JPG 或 PDF，最大 2 MB','file','file','',true)));
 if(!makeup){
 let calcTime=async()=>{let f=modal.querySelector('form');try{let m=await api('api/duration?'+new URLSearchParams({begin:f.begin.value,finish:f.finish.value}));$('#duration').textContent='计假 '+h(m)+' 小时'}catch(e){if($('#duration'))$('#duration').textContent=e.message}};
 modal.querySelector('form').onchange=calcTime;calcTime()
 }
}
function decide(i){let x=items[i];form(x.name+' · '+x.kind,'decide',field('处理结果','state',{'已通过':'通过','已驳回':'驳回'})+field('审批意见','memo','textarea'),{id:x.id})}
function requestInfo(i){let x=items[i];popup(x.name+' · '+x.kind,'<p>'+x.begin_at+' — '+x.finish_at+'</p><p>申请原因　'+esc(x.reason)+'</p><p>'+tag(x.state)+'　'+esc(x.reviewer)+' '+esc(x.decided)+'</p><p>处理意见　'+esc(x.memo||'—')+'</p>'+(x.original?'<p>补卡前　'+esc(x.original)+'</p>':'')+(x.proof?'<a href="/file/'+x.proof+'">下载证明材料</a>':''))}
async function requests(){
 let rs=await api('api/requests');
 main.innerHTML=title('待审批申请可由本人撤销，已处理申请可查看审批意见。',btn('申请补卡','apply(true)')+btn('申请请假','apply(false)','primary'))+'<div class="box"><div class="toolbar"><select id="scope"><option>全部申请</option><option>我的申请</option><option>待审批</option><option>已通过</option><option>已驳回</option></select></div><div id="table"></div></div>';
 $('#scope').onchange=()=>{let v=$('#scope').value;table('申请人 部门 类型 开始时间 结束时间 状态 操作',rs.filter(x=>v==='全部申请'||(v==='我的申请'?x.uid===me.id:x.state===v)),(x,i)=>[esc(x.name),esc(x.department),x.kind,x.begin_at,x.kind.startsWith('补')?'—':x.finish_at,tag(x.state),link('详情','requestInfo('+i+')')+(x.state!=='待审批'?'':x.uid===me.id?link('撤销',"save('decide',{id:"+x.id+",state:'已撤销'},true)"):boss?link('审批','decide('+i+')'):'')])};$('#scope').onchange()
}
function person(i){
 let x=items[i]||{};form(x.id?'编辑员工':'新增员工','admin/'+(x.id?'edit':'add'),(x.id?'':field('账号','account'))+field('姓名','name','text',x.name)+field('部门','dept',deps(),x.dept)+field('角色','rid',{1:roles[1],2:roles[2],3:roles[3]},x.rid||3)+(x.id?field('状态','active',{1:'在职',0:'停用'},x.active):field('初始密码（至少 8 位）','password','password')),x.id?{id:x.id}:{})
}
function importPeople(){form('导入人员','admin/import','<p class="wide">使用导出表的前三列，依次填写账号、姓名、部门编号。保留标题行，每批最多 100 人，角色默认为普通员工。</p>'+field('Excel 文件','file','file')+field('初始密码','password','password'))}
async function people(deptId){
 main.innerHTML=title('选择部门查看成员。通过编辑角色指定部门负责人。',exportBtn('people')+(admin?btn('批量导入','importPeople()')+btn('＋ 新增员工','person()','primary'):''))+'<div class="box"><form class="toolbar" id="filter">'+search()+'<button class="primary">查询</button></form><div id="table"></div></div>';
 if(deptId&&admin)$('#filter').dept.value=deptId;
 async function query(){filter=Object.fromEntries(new FormData($('#filter')));table('账号 姓名 部门 角色 联系方式 状态 操作',await api('api/people?'+new URLSearchParams(filter)),(x,i)=>[esc(x.account),esc(x.name),esc(x.department),roles[x.rid],esc(x.phone||'—'),tag(x.active?'在职':'停用'),admin&&me.id!==x.id?link('编辑','person('+i+')')+link('重置密码',"reset("+x.id+")"):'—'])}
 $('#filter').onsubmit=e=>{e.preventDefault();query()};await query()
}
function reset(id){form('重置密码','admin/reset',field('新密码（至少 8 位）','password','password'),{id})}
function department(i){let x=items[i]||{};form('部门资料','admin/department',field('部门名称','name','text',x.name),x.id?{id:x.id}:{})}
function dept(){main.innerHTML=title('成员数量含停用人员，空部门可删除。',admin?btn('新增部门','department()','primary'):'')+'<div class="box" id="table"></div>';
 table('编号 部门名称 人数 负责人 操作',info.departments,x=>[x.id,esc(x.name),x.total,esc(x.leader||'未指定'),link('查看成员','people('+x.id+')')+(admin?link('修改','department('+items.indexOf(x)+')')+(!x.total?link('删除',"save('admin/removeDept',{id:"+x.id+"},true)"):''):'')])}
function ruleForm(){let x=info.rules[0];form('设置明日起的班次','admin/rule',field('上班','start','time',x.start_at)+field('下班','end','time',x.end_at)+field('午休开始','lunch','time',x.lunch)+field('午休结束','resume','time',x.resume_at)+field('迟到宽限（分）','grace','number',x.grace)+field('工作日（周一至日为 1–7）','week','text',x.weekdays)+field('缺勤判定时间','cutoff','time',x.absence))}
function holiday(){form('添加节假日','admin/holiday',field('日期','day','date')+field('名称','name'))}
function rules(){
 main.innerHTML=title('新规则次日生效，历史规则按生效日保留。',btn('设置班次','ruleForm()','primary'))+'<div class="box" id="table"></div><div class="grid">'+box('节假日',btn('添加休息日','holiday()')+info.holidays.map((x,i)=>'<p>'+x.day_at+'　'+esc(x.name)+(x.day_at>today?link('移除',"save('admin/removeHoliday',{day:'"+x.day_at+"'},true)"):'')+'</p>').join(''))+box('角色权限','<p>部门负责人 · 部门报表及人员导出</p><br>'+btn(info.export?'关闭导出':'允许导出',"save('admin/exportRole',{value:"+(info.export?0:1)+"},true)"))+'</div>';
 table('生效日期 上班 下班 午休 宽限分钟 工作日 缺勤判定',info.rules,x=>[x.effective,x.start_at,x.end_at,x.lunch+' – '+x.resume_at,x.grace,x.weekdays,x.absence])
}
function notice(i){let x=info.notices[i];popup(x.title,'<p>'+x.created+'</p><p>'+esc(x.body)+'</p>')}
function noticeForm(i){let x=info.notices[i]||{};form('公告内容','admin/notice',field('标题','title','text',x.title)+field('显示顺序','pinned',{0:'普通',1:'置顶'},x.pinned)+field('正文','body','textarea',x.body),x.id?{id:x.id}:{})}
function news(){main.innerHTML=title('全员通知与考勤提醒',admin?btn('发布公告','noticeForm()','primary'):'')+'<div class="box" id="table"></div>';table('标题 发布时间 类型 操作',info.notices,(x,i)=>[esc(x.title),x.created,tag(x.pinned?'置顶':'普通'),link('查看','notice('+i+')')+(admin?link('编辑','noticeForm('+i+')')+link('删除',"save('admin/deleteNotice',{id:"+x.id+"},true)"):'')])}
async function logs(){main.innerHTML=title('最近 500 次业务写入与登录操作')+'<div class="box" id="table"></div>';table('时间 账号 操作 结果 耗时',await api('api/logs'),x=>[x.created,esc(x.actor),esc(x.action_name),tag(x.outcome),x.cost+' ms'])}
function profile(){main.innerHTML=title('个人资料与账号设置')+'<div class="grid">'+box(esc(me.name)+'　'+tag(roles[me.rid]),'<p>账号　'+esc(me.account)+'</p><p>部门　'+esc(me.department)+'</p><p>联系　'+esc(me.phone||'未填写')+'</p><hr>'+btn('编辑资料','editProfile()')+' '+btn('修改密码','changePass()'))+box('我的工作',btn('个人考勤日历',"go('clock')")+' '+btn('历史申请',"go('requests')"))+'</div>'}
function editProfile(){form('编辑资料','profile',field('联系方式','phone','text',me.phone,true)+field('头像 · PNG 或 JPG','file','file','',true))}
function changePass(){form('修改密码','profile',field('原密码','old','password')+field('新密码','password','password'),{phone:me.phone||''})}
window.addEventListener('unhandledrejection',e=>notify(e.reason.message,true));
load();
