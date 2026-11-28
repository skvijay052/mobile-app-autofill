const fillPilgrims = (async function fillPilgrims(data, doc=document, loc=location, topLevel=window.top===window.self) {
 if(!topLevel||loc.protocol!=='https:'||(loc.port&&loc.port!=='443')||!['ttdevasthanams.ap.gov.in','tirupatibalaji.ap.gov.in'].includes(loc.hostname))return {error:'Open the official TTD booking form first.'};
 const profiles=Array.isArray(data)?data:data?.profiles;
 const general=Array.isArray(data)?{}:(data?.general||{});
 const darshan={name:['fname','Name'],age:['age','Age'],gender:['gender','Gender'],idType:['photoIdType','Photo ID Proof'],idNumber:['idProofNumber','Photo Id Number']};
 const seva={name:['name','Name'],age:['age','Age'],gender:['gender','Gender'],idType:['idType','Photo ID Proof'],idNumber:['idNumber','Photo ID Number']};
 const generalSpecs={gothram:['pilgrimGothram','Gothram'],email:['pilgrimEmail','Email Address'],city:['pilgrimCity','City'],state:['pilgrimState','State'],country:['pilgrimCountry','Country'],pincode:['pilgrimPincode','Pincode']};
 const norm=s=>String(s||'').trim().toLowerCase().replace(/\s+/g,' ');
 const visible=e=>e.isConnected&&e.getClientRects().length>0&&doc.defaultView.getComputedStyle(e).visibility==='visible';
 const find=(root,spec)=>Array.from(root.querySelectorAll('input[name="'+spec[0]+'"]')).filter(e=>visible(e)&&(!e.hasAttribute('label')||norm(e.getAttribute('label'))===norm(spec[1])));
 const candidates=[];
 for(const scope of doc.querySelectorAll('[class*="_customerDetailsContainer"]'))if(find(scope,darshan.name).length)candidates.push({scope,specs:darshan,kind:'Sri PAT Darshan'});
 // Anchor each Seva form to its Gothram field. Nested layout wrappers can
 // contain the same form, so count each physical form only once.
 for(const anchor of find(doc,generalSpecs.gothram)){
   for(let scope=anchor.parentElement;scope;scope=scope.parentElement){
     if(find(scope,generalSpecs.gothram).length>1)break;
     if(!find(scope,seva.name).length)continue;
     if(!Object.values(generalSpecs).every(spec=>find(scope,spec).length===1))continue;
     candidates.push({scope,specs:seva,kind:'Seva'});
     break;
   }
 }
 if(!candidates.length){
 const counts=Object.fromEntries([...Object.values(darshan),...Object.values(seva),...Object.values(generalSpecs)].map(spec=>[spec[0],find(doc,spec).length]));
 return {error:'QuickFill Firefox 0.12: supported form not found. Open the booking details page. Detected visible fields: '+(Object.entries(counts).filter(([k,v])=>v>0).map(([k,v])=>k+'='+v).join(', ')||'none')};
 }
 if(candidates.length>1)return {error:'Multiple booking forms are visible. Open a single booking details form and try again.'};
 const {scope,specs,kind}=candidates[0],matches=(root,k)=>find(root,specs[k]);
 const names=matches(scope,'name'),keys=Object.keys(specs),rows=[];
 if(!Array.isArray(profiles)||!profiles.length||profiles.length>names.length||(kind!=='Seva'&&names.length!==profiles.length))return {error:'Visible person rows and saved profiles differ. Save exactly one profile per visible pilgrim or Gruhastha row.'};
 for(const name of names){
 let p=name.parentElement,row=null;
 while(p&&p!==scope){
 const fields=Object.fromEntries(keys.map(k=>[k,matches(p,k)]));
 if(keys.every(k=>fields[k].length===1)){row=Object.fromEntries(keys.map(k=>[k,fields[k][0]]));break;}
 if(keys.some(k=>fields[k].length>1))break;p=p.parentElement;
 }
 if(!row)return {error:'Could not uniquely identify the pilgrim row. Enter manually.'};rows.push(row);
 }
 if(new Set(rows.flatMap(r=>Object.values(r))).size!==rows.length*keys.length||keys.some(k=>matches(scope,k).length!==rows.length))return {error:'Ambiguous pilgrim rows. No details were filled.'};
 const idType=s=>{const n=norm(s);return ['aadhaar','aadhaar card','aadhar','aadhar card'].includes(n)?'aadhaar':n;};
 let filled=0,skipped=0;const notes=[];
 let already=0;
 function writeField(e,v,label,replace=false){
   if(!e||!visible(e)){notes.push(label+' moved or disappeared. Tap Auto Fill again.');return;}
   if(e.value===v){already++;return;}
   if(e.disabled||e.readOnly||!['text','number','tel','email'].includes(e.type)){
     notes.push(label+' is locked by the website.');return;
   }
   if(e.value.trim()&&!replace){notes.push(label+' already contains a different value.');return;}
   if(e.maxLength>=0&&v.length>e.maxLength){notes.push(label+' exceeds the website length limit.');return;}
   const original=e.value;
   e.focus({preventScroll:true});
   if(!e.isConnected||doc.activeElement!==e||e.value!==original||e.disabled||e.readOnly){
     notes.push(label+' changed before editing. Review it on the form.');return;
   }
   // A browser edit produces the normal input event for controlled components.
   if(typeof doc.execCommand==='function'){
     e.select();
     doc.execCommand('insertText',false,v);
   }
   if(e.isConnected&&e.value===original){
     const setter=Object.getOwnPropertyDescriptor(doc.defaultView.HTMLInputElement.prototype,'value')?.set;
     if(setter){
       setter.call(e,v);
       e.dispatchEvent(new doc.defaultView.Event('input',{bubbles:true}));
     }
   }
   if(e.isConnected&&e.value===v){
     e.dispatchEvent(new doc.defaultView.Event('change',{bubbles:true}));
   }
   if(doc.activeElement===e)e.blur();
   if(e.isConnected&&e.value===v)filled++;
   else notes.push(label+' was reset or replaced by the website. Check the visible field.');
 }
 // TTD renders these as read-only inputs with an option menu inside each field wrapper.
 const pause=()=>new Promise(resolve=>setTimeout(resolve,50));
 async function waitFor(check){
   for(let attempt=0;attempt<16;attempt++){
     if(check())return true;
     await pause();
   }
   return check();
 }
 async function selectSaved(input,saved,label,canonical){
   if(!saved){notes.push(label+' has no saved choice.');return;}
   const same=value=>canonical(value)===canonical(saved);
   if(input.value){
     if(same(input.value))already++;
     else notes.push(label+' already has a different selection.');
     return;
   }
   if(!await waitFor(()=>input.isConnected&&!input.disabled&&visible(input))){
     notes.push(label+' is unavailable on the website.');return;
   }
   // Find the outermost single-input wrapper without entering another person's row.
   let wrapper=input.parentElement;
   while(wrapper.parentElement && wrapper.parentElement!==scope &&
         wrapper.parentElement.querySelectorAll('input').length===1){
     wrapper=wrapper.parentElement;
   }
   if(!input.readOnly||wrapper.querySelectorAll('input').length!==1){
     notes.push(label+' has an unfamiliar menu. Choose it on the website.');return;
   }
   const popups=()=>Array.from(doc.querySelectorAll('[role="listbox"],[role="menu"]')).filter(visible);
   const previouslyVisible=new Set(popups());
   const localOptions=()=>Array.from(wrapper.querySelectorAll('.dropdown_scroll ul > li')).filter(el=>visible(el)&&!el.closest('[disabled],[aria-disabled="true"]'));
   function choices(){
     const local=localOptions();
     if(local.length)return local.filter(el=>same(el.textContent));
     const linked=(input.getAttribute('aria-controls')||input.getAttribute('aria-owns')||'')
       .split(/\s+/).map(id=>id&&doc.getElementById(id)).filter(el=>el&&visible(el));
     const opened=popups().filter(el=>!previouslyVisible.has(el));
     const roots=[wrapper,...linked];
     if(!linked.length&&opened.length===1)roots.push(opened[0]);
     const hits=new Set();
     for(const root of roots){
       for(const el of root.querySelectorAll('*')){
         if(!visible(el)||!same(el.getAttribute('aria-label')||el.textContent))continue;
         if(el.closest('a,button[type="submit"],[disabled],[aria-disabled="true"]'))continue;
         if(el.closest('button')?.type==='submit'&&el.closest('form'))continue;
         if(el.matches('input,img,svg')||el.contains(input))continue;
         const item=el.closest('[role="option"],[role="menuitem"],li,button');
         hits.add(item&&root.contains(item)?item:el);
       }
     }
     return [...hits].filter(el=>![...hits].some(other=>other!==el&&el.contains(other)));
   }
   function press(el){
     const init={bubbles:true,cancelable:true,view:doc.defaultView,button:0};
     el.dispatchEvent(new doc.defaultView.MouseEvent('mousedown',init));
     if(!el.isConnected||same(input.value))return;
     el.dispatchEvent(new doc.defaultView.MouseEvent('mouseup',init));
     if(el.isConnected&&!same(input.value))el.click();
   }
   // Try ordinary click first, without focusing or blurring a custom menu.
   // Stop as soon as the actual menu is visible, even if the desired choice is absent.
   const menuVisible=()=>localOptions().length>0||choices().length>0;
   if(!menuVisible()&&input.isConnected&&!input.disabled){
     input.scrollIntoView({block:'center',inline:'nearest'});
     input.click();
     await waitFor(()=>menuVisible()||!input.isConnected||!!input.value);
   }
   if(!menuVisible()&&input.isConnected&&!input.disabled&&!input.value){
     const icons=Array.from(wrapper.querySelectorAll('img[alt="dropdown icon"]')).filter(visible);
     if(icons.length===1){
       icons[0].click();
       await waitFor(()=>menuVisible()||!input.isConnected||!!input.value);
     }
   }
   // Compatibility with the already-tested mouse-down menu variant.
   if(!menuVisible()&&input.isConnected&&!input.disabled&&!input.value){
     press(input);
     await waitFor(()=>menuVisible()||!input.isConnected||!!input.value);
   }
   if(!menuVisible()&&input.isConnected&&!input.disabled&&!input.value){
     const icons=Array.from(wrapper.querySelectorAll('img[alt="dropdown icon"]')).filter(visible);
     if(icons.length===1){press(icons[0]);await waitFor(()=>menuVisible()||!input.isConnected||!!input.value);}
   }
   const matches=choices();
   if(matches.length!==1||!input.isConnected||input.disabled||input.value){
     if(input.value&&same(input.value)){already++;return;}
     notes.push(label+(matches.length>1?' has multiple matching options.':' menu check: '+localOptions().length+' visible local options, '+matches.length+' matching choices.')+' Select this field manually.');return;
   }
   const choice=matches[0];
   choice.click();
   if(!await waitFor(()=>input.isConnected&&same(input.value)) && choice.isConnected && input.isConnected && !input.disabled && !input.value){
     press(choice);
     await waitFor(()=>input.isConnected&&same(input.value));
   }
   if(input.isConnected&&same(input.value))filled++;
   else notes.push(label+' menu opened but the choice was not confirmed. Select manually.');
 }
 if(kind==='Seva'){
 for(const [k,spec] of Object.entries(generalSpecs)){
 const e=find(scope,spec)[0],v=String(general[k]||'').trim();
 if(!v){skipped++;notes.push('General Details: enter '+spec[1]+' manually.');continue;}
 if(k==='pincode'&&!/^\d{6}$/.test(v)){skipped++;notes.push('General Details: review six-digit Pincode.');continue;}
 if(k==='email'&&!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(v)){skipped++;notes.push('General Details: review Email Address.');continue;}
 writeField(e,v,spec[1],data.replaceGeneral===true);
 }
 }
 if(rows.length>profiles.length)notes.push('Complete the remaining '+(rows.length-profiles.length)+' Gruhastha row(s) manually.');
 for(let i=0;i<profiles.length;i++){
 const r=rows[i],p=profiles[i]||{},prefix=(kind==='Seva'?'Gruhastha ':'Pilgrim ')+(i+1)+': ';
 const n=String(p.name||'').trim(),a=String(p.age||'').trim();
 if(!n||!/^\d{1,3}$/.test(a)||Number(a)>120||(r.name.value&&norm(r.name.value)!==norm(n))||(r.age.value&&Number(r.age.value)!==Number(a))){skipped+=5;notes.push(prefix+'name or age conflicts with saved profile. Review manually.');continue;}
 for(const [k,v] of [['name',n],['age',a]]){writeField(r[k],v,prefix+specs[k][1]);}
 if(data.manualDropdowns===true){
   for(const [key,canon] of [['gender',norm],['idType',idType]]){
     const e=r[key],v=p[key];
     if(v&&e.value&&canon(e.value)===canon(v))already++;
     else {skipped++;notes.push(prefix+specs[key][1]+': select or review manually on the website.');}
   }
 }else{
   await selectSaved(r.gender,p.gender,prefix+'Gender',norm);
   await selectSaved(r.idType,p.idType,prefix+'Photo ID Proof',idType);
 }
 const id=String(p.idNumber||'').trim();
 if(!id){skipped++;continue;}
 if(r.idType.value&&idType(r.idType.value)===idType(p.idType))await waitFor(()=>r.idNumber.isConnected&&!r.idNumber.disabled&&!r.idNumber.readOnly);
 if(r.idNumber.disabled||r.idNumber.readOnly||!r.idType.value){skipped++;notes.push(prefix+'select Photo ID Proof, then tap AUTO FILL again.');continue;}
 if(!p.idType||idType(r.idType.value)!==idType(p.idType)){skipped++;notes.push(prefix+'ID proof type differs. Enter ID manually.');continue;}
 if(!r.name.isConnected||!r.age.isConnected||norm(r.name.value)!==norm(n)||!r.age.value||Number(r.age.value)!==Number(a)){skipped++;notes.push(prefix+'review name and age before filling ID.');continue;}
 writeField(r.idNumber,id,prefix+'Photo ID Number');
 }
 return {form:kind,filled,already,skipped,notice:notes.length?notes.join('\n'):'Review all fields. Existing values are not overwritten. Fill remaining fields manually.'};
});
(function(){
 if(window.top!==window.self||location.protocol!=='https:'||!['ttdevasthanams.ap.gov.in','tirupatibalaji.ap.gov.in'].includes(location.hostname))return;
 const port=browser.runtime.connectNative('quickfill');
 let busy=false;
 port.onMessage.addListener(async m=>{
  if(!m||m.type!=='fill'||typeof m.id!=='string'||busy)return;
  busy=true;
  try{const result=await fillPilgrims(m.data);port.postMessage({id:m.id,result});}
  catch(_){port.postMessage({id:m.id,result:{error:'Form interaction failed. Review and enter remaining fields manually.'}});}
  finally{busy=false;}
 });
})();
