/* Recover an archive only when aapt has emitted every complete, checksummed
 * local entry but crashed before writing its central directory on this host.
 * No data is guessed, patched or recompiled. Signature generation occurs later. */
const fs=require('node:fs'),zlib=require('node:zlib'),assert=require('node:assert/strict');
const file=process.argv[2];if(!file)throw Error('Expected archive path');
const input=fs.readFileSync(file);let at=0;const entries=[],names=new Set();
const crcTable=Array.from({length:256},(_,i)=>{let v=i;for(let k=0;k<8;k++)v=v&1?0xedb88320^(v>>>1):v>>>1;return v>>>0;});
function crc32(b){let crc=0xffffffff;for(const v of b)crc=crcTable[(crc^v)&255]^(crc>>>8);return (crc^0xffffffff)>>>0;}
while(at<input.length){
 assert.ok(at+30<=input.length,'Truncated local header');assert.equal(input.readUInt32LE(at),0x04034b50,'Unexpected ZIP structure');
 const flags=input.readUInt16LE(at+6),method=input.readUInt16LE(at+8),crc=input.readUInt32LE(at+14),compressed=input.readUInt32LE(at+18),size=input.readUInt32LE(at+22),nl=input.readUInt16LE(at+26),el=input.readUInt16LE(at+28);
 assert.equal(flags&1,0,'Encrypted entries are not supported');assert.ok(size<100000000,'Unreasonable entry size');
 const name=input.subarray(at+30,at+30+nl),text=name.toString('utf8');assert.ok(!names.has(text),'Duplicate entry');names.add(text);
 const start=at+30+nl+el,end=start+compressed;assert.ok(end<=input.length,'Truncated entry data');
 const data=input.subarray(start,end),plain=method===0?data:method===8?zlib.inflateRawSync(data):null;assert.ok(plain,'Unsupported compression');assert.equal(plain.length,size,'Uncompressed size mismatch');assert.equal(crc32(plain),crc,'CRC mismatch');
 entries.push({offset:at,version:input.readUInt16LE(at+4),flags,method,time:input.readUInt16LE(at+10),date:input.readUInt16LE(at+12),crc,compressed,size,name});at=end;
 if(flags&8){assert.ok(at+12<=input.length,'Missing data descriptor');if(input.readUInt32LE(at)===0x08074b50)at+=4;assert.ok(at+12<=input.length,'Truncated descriptor');assert.equal(input.readUInt32LE(at),crc,'Descriptor CRC mismatch');assert.equal(input.readUInt32LE(at+4),compressed,'Descriptor size mismatch');assert.equal(input.readUInt32LE(at+8),size,'Descriptor size mismatch');at+=12;}
}
assert.ok(names.has('AndroidManifest.xml')&&names.has('resources.arsc'),'Incomplete APK resource package');
assert.ok(names.has('assets/index.html')&&names.has('assets/app.js')&&names.has('assets/style.css')&&names.has('assets/clock-core.js'),'Missing application assets');
const central=[];for(const e of entries){const h=Buffer.alloc(46);h.writeUInt32LE(0x02014b50);h.writeUInt16LE(20,4);h.writeUInt16LE(e.version,6);h.writeUInt16LE(e.flags,8);h.writeUInt16LE(e.method,10);h.writeUInt16LE(e.time,12);h.writeUInt16LE(e.date,14);h.writeUInt32LE(e.crc,16);h.writeUInt32LE(e.compressed,20);h.writeUInt32LE(e.size,24);h.writeUInt16LE(e.name.length,28);h.writeUInt32LE(e.offset,42);central.push(h,e.name);}
const directory=Buffer.concat(central),end=Buffer.alloc(22);end.writeUInt32LE(0x06054b50);end.writeUInt16LE(entries.length,8);end.writeUInt16LE(entries.length,10);end.writeUInt32LE(directory.length,12);end.writeUInt32LE(input.length,16);
fs.writeFileSync(file,Buffer.concat([input,directory,end]));console.log('Recovered ZIP central directory; '+entries.length+' complete entries verified with CRC32.');
