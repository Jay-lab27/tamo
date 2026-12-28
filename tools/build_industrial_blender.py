"""Blender 4+ authoring scene from the exact TAMO mobile bind geometry.

Use through Blender's Python API: build_scene(), bake_animations(), export_assets().
Only objects tagged tamo_industrial_generated are replaced; other scenes survive.
"""
import bpy,json,math,re
from pathlib import Path
from mathutils import Matrix,Vector

ROOT=Path(__file__).resolve().parents[1]
DATA=json.loads((ROOT/'output/industrial/authoring/athlete-source.json').read_text(encoding='utf-8'))
OUT=ROOT/'assets/characters/industrial'
OUT.mkdir(parents=True,exist_ok=True)
SCENE='TAMO Industrial Studio'
COLLECTION='TAMO Generated Athletes'
TAG='tamo_industrial_generated'
C=Matrix(((1,0,0,0),(0,0,-1,0),(0,1,0,0),(0,0,0,1)))
CI=C.inverted()
NAMES=DATA['bone_names']
PIVOTS=[Vector(DATA['pivots'][i:i+3]) for i in range(0,len(DATA['pivots']),3)]

def converted(v):return Vector((v[0],-v[2],v[1]))
def world_matrix(values):return C@Matrix([[values[column*4+row] for column in range(4)] for row in range(4)])@CI
def enum_value(items,wanted):return next(item.identifier for item in items if item.identifier==wanted)

def ensure_studio():
    scene=bpy.data.scenes.get(SCENE) or bpy.data.scenes.new(SCENE)
    bpy.context.window.scene=scene
    try:scene.render.engine='BLENDER_EEVEE'
    except TypeError:pass  # Retain an available engine rather than changing user preferences.
    scene.render.resolution_x=1200;scene.render.resolution_y=1200;scene.render.resolution_percentage=100
    scene.world=bpy.data.worlds.get('TAMO Studio World') or bpy.data.worlds.new('TAMO Studio World')
    scene.world.use_nodes=True
    next(n for n in scene.world.node_tree.nodes if n.type=='BACKGROUND').inputs['Strength'].default_value=0
    if hasattr(scene,'eevee'):scene.eevee.taa_render_samples=128
    for name,color in [('Chalk',(.72,.72,.75,1))]:
        mat=bpy.data.materials.get('TAMO '+name) or bpy.data.materials.new('TAMO '+name);mat.use_nodes=True;mat.diffuse_color=color
        bsdf=next(n for n in mat.node_tree.nodes if n.type=='BSDF_PRINCIPLED');bsdf.inputs['Base Color'].default_value=color;bsdf.inputs['Roughness'].default_value=.76
    camera=scene.objects.get('TAMO Studio Camera')
    if camera is None:
        camera=bpy.data.objects.new('TAMO Studio Camera',bpy.data.cameras.new('TAMO 60mm'));scene.collection.objects.link(camera)
    camera.location=(3.2,-5.4,2.6);camera.rotation_euler=(Vector((0,0,.95))-camera.location).to_track_quat('-Z','Y').to_euler();camera.data.lens=60;scene.camera=camera
    for label,position,energy,color,size in [('Key',(-2.8,-3,4),180,(.91,.95,1),3),('Fill',(3,-1.5,2.4),80,(1,1,1),3.4),('Rim',(-1.2,2.5,3),300,(1,.92,.93),2)]:
        obj=scene.objects.get('TAMO '+label)
        if obj is None:
            kind=enum_value(bpy.types.Light.bl_rna.properties['type'].enum_items,'AREA')
            obj=bpy.data.objects.new('TAMO '+label,bpy.data.lights.new('TAMO '+label,kind));scene.collection.objects.link(obj)
        obj.location=position;obj.rotation_euler=(Vector((0,0,.95))-obj.location).to_track_quat('-Z','Y').to_euler();obj.data.energy=energy;obj.data.color=color;obj.data.size=size
    return scene

def collection():
    scene=bpy.data.scenes[SCENE]
    group=bpy.data.collections.get(COLLECTION)
    if group is None:group=bpy.data.collections.new(COLLECTION);scene.collection.children.link(group)
    return group

def mark(obj):obj[TAG]=True;return obj

def material():
    mat=bpy.data.materials.get('TAMO Vertex Polymer') or bpy.data.materials.new('TAMO Vertex Polymer')
    mat.use_nodes=True
    nodes=mat.node_tree.nodes;nodes.clear()
    output=nodes.new('ShaderNodeOutputMaterial')
    bsdf=nodes.new('ShaderNodeBsdfPrincipled')
    bsdf.inputs['Roughness'].default_value=.76
    bsdf.inputs['Metallic'].default_value=.05
    bsdf.inputs['Specular IOR Level'].default_value=.28
    color=nodes.new('ShaderNodeVertexColor');color.layer_name='tamoColor'
    mask=nodes.new('ShaderNodeAttribute');mask.attribute_name='engagement'
    red=nodes.new('ShaderNodeRGB');red.outputs[0].default_value=(.68,.01,.015,1)
    strength=nodes.new('ShaderNodeMath');strength.operation=enum_value(strength.bl_rna.properties['operation'].enum_items,'MULTIPLY');strength.inputs[1].default_value=.22
    links=mat.node_tree.links
    links.new(color.outputs['Color'],bsdf.inputs['Base Color'])
    links.new(mask.outputs['Fac'],strength.inputs[0])
    links.new(red.outputs[0],bsdf.inputs['Emission Color'])
    links.new(strength.outputs[0],bsdf.inputs['Emission Strength'])
    links.new(bsdf.outputs[0],output.inputs['Surface'])
    for node,xy in [(color,(-500,200)),(mask,(-500,-50)),(red,(-270,-180)),(strength,(-270,-40)),(bsdf,(0,100)),(output,(320,100))]:node.location=xy
    mat['description']='Vertex-color matte polymer; schematic muscle attribute drives a small red emission term, no bloom or texture dependency.'
    return mat

def canonical_topology(packed):
    vertices=[];faces=[];occurrences=[];lookup={};loops=[]
    for i in range(0,len(packed),30):
        face=[]
        for offset in range(0,30,10):
            j=i+offset
            key=tuple(round(v,6) for v in packed[j:j+3])+(int(packed[j+9]),)
            if key not in lookup:lookup[key]=len(vertices);vertices.append(converted(packed[j:j+3]));occurrences.append(j)
            face.append(lookup[key])
        if len(set(face))==3:faces.append(face);loops.extend((i,i+10,i+20))
    return vertices,faces,occurrences,loops

def bind_mesh(name,packed,rig,canonical=None,muscles=None,gender=None):
    vertices,faces,occurrences,loops=canonical or canonical_topology(packed)
    actual=[converted(packed[j:j+3]) for j in occurrences]
    mesh=bpy.data.meshes.new(name+' Mesh');mesh.from_pydata(actual,[],faces);mesh.update()
    obj=mark(bpy.data.objects.new(name,mesh));collection().objects.link(obj)
    obj.parent=rig
    mesh.materials.append(material())
    params=mesh.color_attributes.bl_rna.functions['new'].parameters
    colors=mesh.color_attributes.new(name='tamoColor',type=enum_value(params['type'].enum_items,'FLOAT_COLOR'),domain=enum_value(params['domain'].enum_items,'CORNER'))
    normals=[]
    for loop,j in zip(mesh.loops,loops):
        rgb=packed[j+6:j+9]+[1]
        if hasattr(colors.data[loop.index],'color_srgb'):colors.data[loop.index].color_srgb=rgb
        else:colors.data[loop.index].color=rgb
        normals.append(converted(packed[j+3:j+6]))
    for face in mesh.polygons:face.use_smooth=False
    mesh.normals_split_custom_set(normals)
    groups=[obj.vertex_groups.new(name=n) for n in NAMES]
    replace=enum_value(groups[0].bl_rna.functions['add'].parameters['type'].enum_items,'REPLACE')
    for vertex,j in enumerate(occurrences):
        bone=int(packed[j+9]);y=packed[j+1];parent=DATA['parents'][bone]
        weight=1
        if bone in (2,3,6,7,8,9):
            t=max(0,min(1,(PIVOTS[bone].y+.020-y)/.12));weight=t*t*(3-2*t)
        if weight>0:groups[bone].add([vertex],weight,replace)
        if parent>=0 and weight<1:groups[parent].add([vertex],1-weight,replace)
    modifier=obj.modifiers.new('Shared 12-bone rig',enum_value(obj.modifiers.bl_rna.functions['new'].parameters['type'].enum_items,'ARMATURE'));modifier.object=rig;modifier.use_deform_preserve_volume=True
    params=mesh.attributes.bl_rna.functions['new'].parameters
    engagement=mesh.attributes.new(name='engagement',type=enum_value(params['type'].enum_items,'FLOAT'),domain=enum_value(params['domain'].enum_items,'POINT'))
    if muscles:
        names=DATA['muscle_names']
        for vertex,j in enumerate(occurrences):
            index=muscles[j//10];label=names[index] if index>=0 else ''
            engagement.data[vertex].value=.75 if label=='Quads' else .30 if label=='Glutes' else 0
    obj['gender']=gender or 'accessory'
    obj['mobile_triangle_count']=len(packed)//30
    obj['source']='output/industrial/authoring/athlete-source.json; same mobile vertices and attachment IDs'
    return obj,(vertices,faces,occurrences,loops)

def rig_object(name,data=None):
    armature=data or bpy.data.armatures.new('TAMO Shared Skeleton')
    obj=mark(bpy.data.objects.new(name,armature));collection().objects.link(obj)
    if data is not None:
        bpy.context.view_layer.update()
        return obj
    bpy.context.view_layer.objects.active=obj;obj.select_set(True)
    modes=bpy.ops.object.mode_set.get_rna_type().properties['mode'].enum_items
    bpy.ops.object.mode_set(mode=enum_value(modes,'EDIT'))
    endpoints={0:PIVOTS[0]+Vector((0,.16,0)),1:Vector((0,1.45,0)),2:PIVOTS[6],3:PIVOTS[7],4:PIVOTS[8],5:PIVOTS[9],6:Vector((-.34,.94,.04)),7:Vector((.34,.94,.04)),8:PIVOTS[10],9:PIVOTS[11],10:PIVOTS[10]+Vector((0,0,.16)),11:PIVOTS[11]+Vector((0,0,.16))}
    for i,name in enumerate(NAMES):
        bone=armature.edit_bones.new(name);bone.head=converted(PIVOTS[i]);bone.tail=converted(endpoints[i])
    for i,parent in enumerate(DATA['parents']):
        if parent>=0:armature.edit_bones[NAMES[i]].parent=armature.edit_bones[NAMES[parent]]
    bpy.ops.object.mode_set(mode=enum_value(modes,'OBJECT'))
    obj.select_set(False);obj.show_in_front=True
    return obj

def add_correctives(obj):
    obj.shape_key_add(name='Basis')
    for bone in (2,3,4,5,6,7,8,9):
        pivot=converted(PIVOTS[bone]);key=obj.shape_key_add(name='Corrective '+NAMES[bone])
        for i,vertex in enumerate(obj.data.vertices):
            distance=(vertex.co-pivot).length
            if distance<.12:
                radial=vertex.co-pivot
                if radial.length>.001:key.data[i].co+=radial.normalized()*(.004*(1-distance/.12))
        driver=key.driver_add('value').driver
        for axis in 'XYZ':
            variable=driver.variables.new();variable.name='bend'+axis;variable.type=enum_value(variable.bl_rna.properties['type'].enum_items,'TRANSFORMS')
            target=variable.targets[0];target.id=obj.parent;target.bone_target=NAMES[bone];target.transform_type=enum_value(target.bl_rna.properties['transform_type'].enum_items,'ROT_'+axis);target.transform_space=enum_value(target.bl_rna.properties['transform_space'].enum_items,'LOCAL_SPACE')
        driver.expression='min(1.0,sqrt(bendX*bendX+bendY*bendY+bendZ*bendZ)/1.6)'

def controls(rig):
    for label,bone,position in [('hand.L',6,Vector((-.34,.94,.04))),('hand.R',7,Vector((.34,.94,.04))),('foot.L',8,PIVOTS[10]),('foot.R',9,PIVOTS[11])]:
        control=mark(bpy.data.objects.new(rig.name+' IK '+label,None));collection().objects.link(control)
        control.location=rig.location+converted(position);control.empty_display_size=.07
        constraint=rig.pose.bones[NAMES[bone]].constraints.new(enum_value(rig.pose.bones[NAMES[bone]].constraints.bl_rna.functions['new'].parameters['type'].enum_items,'IK'));constraint.target=control;constraint.chain_count=2;constraint.influence=0
        control['usage']='Set corresponding IK influence to 1 for manual posing; baked FK actions default to influence 0.'

def floor_stage(x):
    vertices=[];faces=[]
    for r in (.55,.48):
        for i in range(64):
            a=i*2*math.pi/64;b=(i+1)*2*math.pi/64;offset=len(vertices)
            vertices.extend([(x+math.cos(a)*r,math.sin(a)*r,.001),(x+math.cos(b)*r,math.sin(b)*r,.001),(x+math.cos(b)*(r-.0025),math.sin(b)*(r-.0025),.001),(x+math.cos(a)*(r-.0025),math.sin(a)*(r-.0025),.001)])
            faces.append((offset,offset+1,offset+2,offset+3))
    mesh=bpy.data.meshes.new('TAMO Ring');mesh.from_pydata(vertices,[],faces)
    obj=mark(bpy.data.objects.new('TAMO Ring '+str(x),mesh));collection().objects.link(obj);mesh.materials.append(bpy.data.materials['TAMO Chalk'])

def build_scene():
    ensure_studio()
    for obj in list(collection().objects):
        if obj.get(TAG):bpy.data.objects.remove(obj,do_unlink=True)
    for action in list(bpy.data.actions):
        if action.get('source')=='Actual app IndustrialCharacterAnimator matrices' and action.users<=1:
            bpy.data.actions.remove(action)
    for obj in bpy.context.selected_objects:obj.select_set(False)
    canonical=canonical_topology(DATA['models']['Female']['body'])
    male=rig_object('TAMO Male Rig');female=rig_object('TAMO Female Rig',male.data)
    male.location.x=-.57;female.location.x=.57
    bodies=[]
    for gender,rig in [('Male',male),('Female',female)]:
        model=DATA['models'][gender]
        body,_=bind_mesh('TAMO '+gender+' Body',model['body'],rig,canonical,model['muscle_ids'],gender)
        bodies.append(body)
        if model['hair']:bind_mesh('TAMO '+gender+' Hair',model['hair'],rig,gender=gender)
        add_correctives(body);controls(rig);floor_stage(rig.location.x)
    # Gender shapes have exactly the same welded vertex ordering.
    for body,other in [(bodies[0],bodies[1]),(bodies[1],bodies[0])]:
        key=body.shape_key_add(name='Other body proportions')
        for i,vertex in enumerate(other.data.vertices):key.data[i].co=vertex.co
    vertices=[];faces=[]
    def line(a,b):
        side=(Vector((0,0,1)).cross(Vector(b)-Vector(a))).normalized()*.0009
        start=len(vertices);vertices.extend([Vector(a)-side,Vector(b)-side,Vector(b)+side,Vector(a)+side]);faces.append(tuple(range(start,start+4)))
    for i in range(-10,11):line((i*.18,-1.2,0), (i*.18,1.2,0))
    for i in range(-7,8):line((-1.8,i*.18,0), (1.8,i*.18,0))
    mesh=bpy.data.meshes.new('TAMO Technical Floor Grid');mesh.from_pydata(vertices,[],faces)
    obj=mark(bpy.data.objects.new('TAMO Technical Floor Grid',mesh));collection().objects.link(obj)
    mat=bpy.data.materials.get('TAMO Grid') or bpy.data.materials.new('TAMO Grid');mat.use_nodes=True
    bsdf=next(n for n in mat.node_tree.nodes if n.type=='BSDF_PRINCIPLED');bsdf.inputs['Base Color'].default_value=(.03,.035,.04,1);bsdf.inputs['Roughness'].default_value=.9;mesh.materials.append(mat)
    bpy.context.scene.frame_set(1)
    bpy.context.scene['mobile_pipeline']='Shared procedural topology; cached GPU-skinned companion and authored IK exercise poses; no remote assets.'
    print(json.dumps({'bodies':[(o.name,len(o.data.vertices),len(o.data.polygons)) for o in bodies],'shared_armature_data':male.data==female.data,'source_triangles':{g:len(m['body'])//30 for g,m in DATA['models'].items()}}))

def bake_animations():
    male=bpy.data.objects['TAMO Male Rig'];female=bpy.data.objects['TAMO Female Rig']
    qmode=enum_value(male.pose.bones[0].bl_rna.properties['rotation_mode'].enum_items,'QUATERNION')
    for rig in (male,female):
        rig.animation_data_create()
        for bone in rig.pose.bones:bone.rotation_mode=qmode
    for name,clip in DATA['clips'].items():
        action=bpy.data.actions.new('TAMO '+name);action.use_fake_user=True;male.animation_data.action=action
        for frame,values in enumerate(clip['matrices']):
            desired=[world_matrix(values[i*16:(i+1)*16])@male.data.bones[NAMES[i]].matrix_local for i in range(12)]
            for i,bone_name in enumerate(NAMES):
                bone=male.pose.bones[bone_name];rest=bone.bone.matrix_local;parent=DATA['parents'][i]
                bone.matrix_basis=rest.inverted()@male.data.bones[NAMES[parent]].matrix_local@desired[parent].inverted()@desired[i] if parent>=0 else rest.inverted()@desired[i]
                bone.keyframe_insert('location',frame=frame,group=bone_name);bone.keyframe_insert('rotation_quaternion',frame=frame,group=bone_name);bone.keyframe_insert('scale',frame=frame,group=bone_name)
        action['loop']=clip['loop'];action['sample_rate']=30;action['source']='Actual app IndustrialCharacterAnimator matrices'
        male.animation_data.action=None
        track=male.animation_data.nla_tracks.new();track.name=name
        strip=track.strips.new(name,0,action);strip.mute=name!='Idle'
        if hasattr(strip,'action_slot') and len(action.slots):strip.action_slot=action.slots[0]
        track2=female.animation_data.nla_tracks.new();track2.name=name
        strip2=track2.strips.new(name,0,action);strip2.mute=name!='Idle'
        if hasattr(strip2,'action_slot') and len(action.slots):strip2.action_slot=action.slots[0]
    bpy.context.scene.render.fps=30;bpy.context.scene.frame_start=0;bpy.context.scene.frame_end=len(DATA['clips']['Idle']['matrices'])-1;bpy.context.scene.frame_set(0)
    print(json.dumps({'clips':list(DATA['clips']),'shared_action_data':True,'fps':30}))

def save_blend():
    bpy.ops.wm.save_as_mainfile(filepath=str(OUT/'TAMO_Industrial_Studio.blend'),copy=True)
    print('Saved '+str(OUT/'TAMO_Industrial_Studio.blend'))

def export_assets():
    """Portable textureless GLBs; authoring-only proportion/corrective keys stay in .blend.

    Native TAMO uses the corresponding packed source geometry, not a GLB decoder.
    """
    cls=bpy.types.Operator.bl_rna_get_subclass_py(bpy.ops.export_scene.gltf.get_rna_type().identifier)
    fmt=None
    for base in cls.__mro__:
        prop=base.__dict__.get('__annotations__',{}).get('export_format')
        if prop:
            items=prop.keywords['items'](None,bpy.context)
            fmt=next(item[0] for item in items if item[0]=='GLB')
    props=bpy.ops.export_scene.gltf.get_rna_type().properties
    mode=enum_value(props['export_animation_mode'].enum_items,'ACTIONS')
    color_mode=enum_value(props['export_vertex_color'].enum_items,'NAME')
    # glTF supports vertex-color PBR, but not arbitrary Blender attribute emission.
    portable=material().copy();portable.name='TAMO Portable Matte'
    node=next(n for n in portable.node_tree.nodes if n.type=='BSDF_PRINCIPLED')
    for link in list(portable.node_tree.links):
        if link.to_socket in (node.inputs['Emission Color'],node.inputs['Emission Strength']):portable.node_tree.links.remove(link)
    node.inputs['Emission Strength'].default_value=0
    results=[]
    try:
        for gender in ('Male','Female'):
            for obj in bpy.context.selected_objects:obj.select_set(False)
            rig=bpy.data.objects['TAMO '+gender+' Rig'];old_x=rig.location.x
            meshes=[o for o in collection().objects if o.type=='MESH' and o.parent==rig]
            originals=[list(o.data.materials) for o in meshes]
            try:
                rig.location.x=0;rig.select_set(True);bpy.context.view_layer.objects.active=rig
                for obj in meshes:obj.select_set(True);obj.data.materials.clear();obj.data.materials.append(portable)
                path=OUT/('TAMO_'+gender+'.glb')
                bpy.ops.export_scene.gltf(filepath=str(path),export_format=fmt,use_selection=True,export_animations=True,export_animation_mode=mode,export_nla_strips=True,export_morph=False,export_vertex_color=color_mode,export_vertex_color_name='tamoColor',export_all_vertex_colors=False,export_draco_mesh_compression_enable=False)
                results.append({'gender':gender,'path':str(path),'bytes':path.stat().st_size})
            finally:
                rig.location.x=old_x
                for obj,mats in zip(meshes,originals):
                    obj.data.materials.clear()
                    for mat in mats:obj.data.materials.append(mat)
    finally:
        bpy.data.materials.remove(portable)
    (OUT/'export-receipt.json').write_text(json.dumps(results,indent=2),encoding='utf-8')
    print(json.dumps(results))
