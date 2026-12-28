"""Read-only validation of the actual Blender GLB export, including skin weights."""
import json,math,struct
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
expected={'TAMO Idle','TAMO Walk','TAMO Run','TAMO Celebrate'}
report=[]
for path in sorted((ROOT/'assets/characters/industrial').glob('*.glb')):
    raw=path.read_bytes();magic,version,size=struct.unpack_from('<4sII',raw)
    assert magic==b'glTF' and version==2 and size==len(raw)
    length,kind=struct.unpack_from('<II',raw,12);assert kind==0x4e4f534a
    data=json.loads(raw[20:20+length]);offset=20+length
    blength,bkind=struct.unpack_from('<II',raw,offset);assert bkind==0x004e4942
    binary=raw[offset+8:offset+8+blength]
    assert len(binary)>=data['buffers'][0]['byteLength']
    def accessor(index):
        a=data['accessors'][index];view=data['bufferViews'][a['bufferView']]
        codes={5120:'b',5121:'B',5122:'h',5123:'H',5125:'I',5126:'f'}
        sizes={'SCALAR':1,'VEC2':2,'VEC3':3,'VEC4':4,'MAT4':16}
        code=codes[a['componentType']];count=sizes[a['type']];fmt='<'+code*count
        stride=view.get('byteStride',struct.calcsize(fmt));start=view.get('byteOffset',0)+a.get('byteOffset',0)
        assert start+(a['count']-1)*stride+struct.calcsize(fmt)<=len(binary)
        return [struct.unpack_from(fmt,binary,start+i*stride) for i in range(a['count'])]
    assert len(data['skins'])==1 and len(data['skins'][0]['joints'])==12
    assert {a['name'] for a in data['animations']}==expected
    assert not data.get('images')
    triangles=vertices=0;max_weight_error=0.;max_normal_error=0.
    for mesh in data['meshes']:
        for primitive in mesh['primitives']:
            attributes=primitive['attributes']
            assert {'POSITION','NORMAL','COLOR_0','JOINTS_0','WEIGHTS_0'}<=attributes.keys()
            positions=accessor(attributes['POSITION']);normals=accessor(attributes['NORMAL']);weights=accessor(attributes['WEIGHTS_0']);joints=accessor(attributes['JOINTS_0'])
            vertices+=len(positions);triangles+=len(accessor(primitive['indices']))//3
            assert all(math.isfinite(v) for p in positions for v in p)
            for n in normals:max_normal_error=max(max_normal_error,abs(math.sqrt(sum(v*v for v in n))-1))
            for w,j in zip(weights,joints):
                max_weight_error=max(max_weight_error,abs(sum(w)-1));assert all(0<=i<12 for i in j)
    assert max_normal_error<.002 and max_weight_error<.0001
    clips={}
    for animation in data['animations']:
        durations=[accessor(s['input'])[-1][0] for s in animation['samplers']]
        clips[animation['name']]={'channels':len(animation['channels']),'seconds':max(durations)}
        assert all(v>0 for v in durations)
        expected_seconds={'TAMO Idle':3.8,'TAMO Walk':3.2,'TAMO Run':2.5,'TAMO Celebrate':3.2}[animation['name']]
        assert abs(max(durations)-expected_seconds)<.0001,'Extra hold frame at loop boundary'
        if animation['name']!='TAMO Celebrate':
            largest=0.;worst=None
            for index,sampler in enumerate(animation['samplers']):
                values=accessor(sampler['output']);a,b=values[0],values[-1]
                delta=math.sqrt(sum((x-y)**2 for x,y in zip(a,b)))
                # Quaternions q and -q describe the same rotation.
                if len(a)==4:delta=min(delta,math.sqrt(sum((x+y)**2 for x,y in zip(a,b))))
                if delta>largest:largest=delta;worst=(index,a,b)
            clips[animation['name']]['loop_endpoint_error']=largest
            assert largest<.001,f'{animation["name"]} exported loop discontinuity {largest}: {worst}'
    report.append({'file':path.name,'bytes':len(raw),'triangles':triangles,'exported_vertices':vertices,'joints':12,'images':0,'max_weight_sum_error':max_weight_error,'max_normal_length_error':max_normal_error,'clips':clips})
out=ROOT/'output/industrial/glb-validation.json';out.write_text(json.dumps(report,indent=2),encoding='utf-8')
print(json.dumps(report,indent=2))
