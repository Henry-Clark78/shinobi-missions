// 16px item sprite. Keep each symbol as one texel, including the transparent corners.
import {writeFileSync} from 'node:fs';
import {deflateSync} from 'node:zlib';
const rows = [
  '.....######.....',
  '...##bbbbbb##...',
  '..#bdrrkrkrdb#..',
  '.#bdsh###rrrdb#.',
  '.#dswwr##drrrd#.',
  '#brhwrssrshdrrb#',
  '#brsdrs##rsdrrb#',
  '#brsrk####krrrb#',
  '#brsrk####krdrb#',
  '#brsdrr##rr###b#',
  '#br##drrrrd##rb#',
  '.#d###rddrrrrd#.',
  '.#bd#krrrrrrdb#.',
  '..#bddrrrrddb#..',
  '...##bbbbbb##...',
  '.....######.....'
];
const colors = {'.':'00000000','#':'100c19ff',b:'470f21ff',d:'aa152aff',
  r:'ed2735ff',s:'ff4946ff',h:'ff9880ff',w:'fff2ceff',k:'560d21ff'};
function int(v) { const b=Buffer.alloc(4);b.writeUInt32BE(v>>>0);return b; }
function chunk(name,data) {
  const bytes=Buffer.concat([Buffer.from(name),data]);
  let crc=-1;
  for(const byte of bytes){
    crc^=byte;
    for(let n=0;n<8;n++)crc=(crc>>>1)^((crc&1)?0xedb88320:0);
  }
  return Buffer.concat([int(data.length),bytes,int(~crc)]);
}
const pixels=Buffer.concat(rows.map(row=>{
  if(row.length!==16) throw new Error(row);
  return Buffer.from('00'+[...row].map(c=>colors[c]).join(''),'hex');
}));
const png=Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),
  chunk('IHDR',Buffer.concat([int(16),int(16),Buffer.from([8,6,0,0,0])])),
  chunk('IDAT',deflateSync(pixels)),chunk('IEND',Buffer.alloc(0))]);
writeFileSync(new URL('../src/main/resources/assets/shinobi_accessories/textures/item/sharingan.png',import.meta.url),png);
