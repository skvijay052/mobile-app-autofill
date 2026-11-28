(function fillPilgrims(profiles, doc=document, loc=location, topLevel=window.top===window.self) {
 if(!topLevel||loc.protocol!=='https:'||(loc.port&&loc.port!=='443')||!['ttdevasthanams.ap.gov.in','tirupatibalaji.ap.gov.in'].includes(loc.hostname))return {error:'Open the official TTD booking form first.'};
 const specs={name:['fname','Name'],age:['age','Age'],gender:['gender','Gender'],idType:['photoIdType','Photo ID Proof'],idNumber:['idProofNumber','Photo Id Number']};
 const norm=s=>String(s||'').trim().toLowerCase().replace(/\s+/g,' ');
 const visible=e=>e.isConnected&&e.getClientRects().length>0&&doc.defaultView.getComputedStyle(e).visibility==='visible';
 const matches=(root,k)=>Array.from(root.querySelectorAll('input[name="'+specs[k][0]+'"]')).filter(e=>visible(e)&&norm(e.getAttribute('label'))===norm(specs[k][1]));
 const scopes=Array.from(doc.querySelectorAll('[class*="_customerDetailsContainer"]')).filter(s=>matches(s,'name').length>0);
 if(scopes.length!==1)return {error:'Supported Sri PAT pilgrim form not found. Open Pilgrim Details and try again.'};
 const scope=scopes[0],names=matches(scope,'name'),keys=Object.keys(specs),rows=[];
 if(!Array.isArray(profiles)||!profiles.length||names.length!==profiles.length)return {error:'Ticket count and saved pilgrim count differ. Match them before filling.'};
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
 function setEmpty(e,v){
 if(!v||!visible(e)||e.disabled||e.readOnly||e.value||!['text','number','tel'].includes(e.type))return false;
 if(e.maxLength>=0&&v.length>e.maxLength)return false;
 const setter=Object.getOwnPropertyDescriptor(doc.defaultView.HTMLInputElement.prototype,'value')?.set;
 if(!setter)return false;setter.call(e,v);if(e.value!==v)return false;
 e.dispatchEvent(new doc.defaultView.Event('input',{bubbles:true}));e.dispatchEvent(new doc.defaultView.Event('change',{bubbles:true}));return e.isConnected&&e.value===v;
 }
 for(let i=0;i<rows.length;i++){
 const r=rows[i],p=profiles[i]||{},prefix='Pilgrim '+(i+1)+': ';
 const n=String(p.name||'').trim(),a=String(p.age||'').trim();
 if(!n||!/^\d{1,3}$/.test(a)||Number(a)>120||(r.name.value&&norm(r.name.value)!==norm(n))||(r.age.value&&Number(r.age.value)!==Number(a))){skipped+=5;notes.push(prefix+'name or age conflicts with saved profile. Review manually.');continue;}
 for(const [k,v] of [['name',n],['age',a]]){if(setEmpty(r[k],v))filled++;else skipped++;}
 for(const [k,label] of [['gender','Gender'],['idType','Photo ID Proof']]){
 skipped++;if(!r[k].value)notes.push(prefix+'select '+label+' manually.');
 else if(p[k]&&(k==='idType'?idType(r[k].value)!==idType(p[k]):norm(r[k].value)!==norm(p[k])))notes.push(prefix+'review '+label+'; differs from saved choice.');
 }
 const id=String(p.idNumber||'').trim();
 if(!id){skipped++;continue;}
 if(r.idNumber.disabled||r.idNumber.readOnly||!r.idType.value){skipped++;notes.push(prefix+'select Photo ID Proof, then tap AUTO FILL again.');continue;}
 if(!p.idType||idType(r.idType.value)!==idType(p.idType)){skipped++;notes.push(prefix+'ID proof type differs. Enter ID manually.');continue;}
 if(!r.name.isConnected||!r.age.isConnected||norm(r.name.value)!==norm(n)||!r.age.value||Number(r.age.value)!==Number(a)){skipped++;notes.push(prefix+'review name and age before filling ID.');continue;}
 if(setEmpty(r.idNumber,id))filled++;else skipped++;
 }
 return {filled,skipped,notice:notes.length?notes.join('\n'):'Review all fields. Existing values are not overwritten. Fill remaining fields manually.'};
})
