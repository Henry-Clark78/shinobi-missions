// Rebuild the two voxel models and their original, indexed steel palettes with
// "node tools/models.mjs". The exported resources are ready for Gradle as-is.
import {writeFileSync} from 'node:fs';
import {deflateSync} from 'node:zlib';
import assert from 'node:assert/strict';
const root = new URL('../src/main/resources/assets/shinobi_tools/', import.meta.url);
const size=32;
const ink=['000000','10121b','181c28','222936','303949','454f60','606f80','8497a8',
           'afbeca','e2eef2','635348','967d64','c7ab83','e6cfac','f5e4c8','fff3d9'];
const cell=(shade,depth)=>({shade,depth});
const empty=cell(0,0);
function star(u,v) {
  const x=u-15.5,y=v-15.5,a=Math.max(Math.abs(x),Math.abs(y)),b=Math.min(Math.abs(x),Math.abs(y));
  const r=Math.hypot(x,y);
  const edge=.515*(16-a)+.42-b;
  if (edge<0 || r<3.44) return empty;
  const ridge=Math.abs(x)>Math.abs(y) ? (x>0?-y:y) : (y>0?x:-x);
  const light=x*.72+y;
  if (r<4.53) return cell(light<-2 ? 9 : light<0 ? 7 : light>3 ? 5 : 6,1.65);
  if (r<5.24) return cell(light<1 ? 3 : 1,1.50);
  if (edge<.92) return cell(light<-9 ? 7 : light<2 ? 4 : 1,.58);
  if (edge<1.75) return cell(light<0 ? 8 : ridge>0 ? 6 : 4,.78);
  if (b===.5) return cell(ridge>0 ? (light<0?6:5) : 1,1.28);
  if (ridge>0) return cell(light<0 ? 4 : 3,1.04);
  return cell(light>7 ? 1 : 2,1.04);
}
function kunai(u,v) {
  const x=u-15.5, a=Math.abs(x);
  if(v>=24){
    const r=Math.hypot(x,v-27.5);
    if (r>4.13 || r<2.0) return empty;
    const light=x+v-27.5;
    if (r>3.28) return cell(light<-3?6:1,1.02);
    return cell(light<-2 ? 8 : light<1 ? 4 : light>3 ? 5 : 2,1.39);
  }
  if (v>=17) {
    if (a>2) return empty;
    if(v===17 || v===23) return cell(x<0 ? (a<1?7:4) : (a<1?3:1),2.15);
    const fold=(v+(x>0?1:0))%2===0;
    return cell((x===-1.5 ? 13 : x===-.5 ? 15 : x===.5 ? 14 : 12)-(fold?1:0),fold?1.91:1.81);
  }
  const w=[1,1,1,2,2,2,3,3,4,4,4,5,5,6,6,4,2][v];
  if(a>w) return empty;
  const edge=w-a;
  if(edge<1) return cell(x<0 ? (v===0 || v===7 || v===12 ? 9 : v<14 ? 7 : 4) : 1, .55);
  if(v===15 || v===16) return cell(x<0?4:1,1.14);
  if(a===.5) return cell(x<0 ? (v<8?6:5) : 1,1.76);
  if(edge<2) return cell(x<0 ? (v<12?8:7) : (v>11?3:4),.85);
  return cell(x<0 ? (v<10?4:3) : 2,1.28);
}
function word(v) {
  const b=Buffer.alloc(4); b.writeUInt32BE(v>>>0); return b;
}
function chunk(type,bytes) {
  const data=Buffer.concat([Buffer.from(type),bytes]);
  let crc=0xffffffff;
  for (const b of data) {
    crc^=b;
    for(let k=0;k<8;k++)crc=(crc>>>1)^((crc&1)?0xedb88320:0);
  }
  return Buffer.concat([word(bytes.length),data,word(~crc)]);
}
function texture(grid) {
  let data=[];
  for(const row of grid) {
    data.push(0);
    for (const pixel of row) data.push(...Buffer.from(ink[pixel.shade],'hex'),pixel.shade===0?0:255);
  }
  return Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),
    chunk('IHDR',Buffer.concat([word(size),word(size),Buffer.from([8,6,0,0,0])])),
    chunk('IDAT',deflateSync(Buffer.from(data))),chunk('IEND',Buffer.alloc(0))]);
}
const view=(rotation,translation,scale)=>({rotation,translation,scale:[scale,scale,scale]});
function transforms(star) {
  const right=view(star?[0,-53,14]:[0,-61,-19],star?[.1,3.1,.45]:[.5,2.9,.55],star?.45:.66);
  const third=view(star?[0,-73,17]:[0,-90,9],star?[0,2.3,.45]:[0,2.6,.4],star?.49:.83);
  const left=({rotation:[a,b,c],...rest})=>({rotation:[a,-b,-c],...rest});
  return {
    gui:view([0,0,star?-16:-39],[0,0,0],star?1:1.14),
    firstperson_righthand:right,firstperson_lefthand:left(right),
    thirdperson_righthand:third,thirdperson_lefthand:left(third),
    ground:view([0,0,star?-16:-37],[0,2,0],.53),
    fixed:view([0,180,star?-16:-39],[0,0,0],star?1:1.08)
  };
}
function bake(name,sample) {
  const grid=Array.from({length:size},(_,y)=>Array.from({length:size},(_,x)=>sample(x,y)));
  const used=grid.map(row=>row.map(c=>!c.depth));
  const elements=[];
  // Merge adjacent pixels at the same elevation. Retain the front/back UVs
  // and wrap each exposed side in its adjacent row of edge pixels.
  for(let y=0;y<size;y++)for(let x=0;x<size;x++){
    if(used[y][x])continue;
    const d=grid[y][x].depth;
    const match=(i,j)=>grid[j]?.[i]?.depth===d && !used[j][i];
    let w=1,h=1;
    while(match(x+w,y))w++;
    while(Array.from({length:w},(_,i)=>match(x+i,y+h)).every(Boolean))h++;
    for(let j=0;j<h;j++) for(let i=0;i<w;i++)used[y+j][x+i]=true;
    const face=(...uv)=>({uv:uv.map(k=>k/2),texture:'#steel'});
    const faces={south:face(x,y,x+w,y+h),north:face(x+w,y,x,y+h)};
    const open=(i,j)=>(grid[j]?.[i]?.depth??0)<d;
    for(let j=0;j<h;j++){
      if(open(x-1,y+j))faces.west=face(x,y,x+1,y+h);
      if(open(x+w,y+j))faces.east=face(x+w-1,y,x+w,y+h);
    }
    for(let i=0;i<w;i++){
      if(open(x+i,y-1))faces.up=face(x,y,x+w,y+1);
      if(open(x+i,y+h))faces.down=face(x,y+h-1,x+w,y+h);
    }
    elements.push({from:[x/2,16-(y+h)/2,8-d/2],to:[(x+w)/2,16-y/2,8+d/2],faces});
  }
  assert(used.flat().every(Boolean));
  assert(grid[0][15].depth>0 && grid[31][16].depth>0);
  assert.equal(grid[name==='shuriken'?15:27][15].depth,0);
  const id='shinobi_tools:item/'+name;
  const header=JSON.stringify({gui_light:'front',ambientocclusion:false,
       textures:{steel:id,particle:id},display:transforms(name==='shuriken')},null,2);
  const json=header.slice(0,-2)+',\n  "elements": [\n    '+elements.map(e=>JSON.stringify(e)).join(',\n    ')+'\n  ]\n}\n';
  JSON.parse(json);
  writeFileSync(new URL('models/item/'+name+'.json',root),json);
  writeFileSync(new URL('textures/item/'+name+'.png',root),texture(grid));
  console.log(name,elements.length,'cuboids',elements.reduce((n,x)=>n+Object.keys(x.faces).length,0),'faces');
}
bake('shuriken',star);
bake('kunai',kunai);
