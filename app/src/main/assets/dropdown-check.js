(function(){
 if(location.protocol!=='https:'||!['ttdevasthanams.ap.gov.in','tirupatibalaji.ap.gov.in'].includes(location.hostname)||(location.port&&location.port!=='443')||window.top!==window.self)return {error:'Open the official booking form.'};
 const visible=e=>e.isConnected&&e.getClientRects().length>0&&getComputedStyle(e).visibility==='visible';
 const all=Array.from(document.querySelectorAll('input[name="gender"],input[name="idType"],input[name="photoIdType"]')).filter(visible);
 const menus=Array.from(document.querySelectorAll('.dropdown_scroll')).filter(visible);
 const options=menus.flatMap(m=>Array.from(m.querySelectorAll('ul > li')).filter(visible));
 const fields=all.map((e,i)=>{
 let wrapper=e.parentElement;
 while(wrapper.parentElement&&wrapper.parentElement.querySelectorAll('input').length===1)wrapper=wrapper.parentElement;
 return {field:e.name,index:i+1,disabled:e.disabled,local:options.filter(o=>wrapper.contains(o)).length};
 });
 return {fields,menus:menus.length,options:options.length,roleMenus:Array.from(document.querySelectorAll('[role="listbox"],[role="menu"]')).filter(visible).length};
})()