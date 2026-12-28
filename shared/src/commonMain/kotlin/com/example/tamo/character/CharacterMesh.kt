package com.example.tamo.character

import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import tamo.shared.generated.resources.Res

internal data class CharacterPixels(val colors:IntArray,val attachments:IntArray)
internal fun characterBone(x:Int,y:Int):Int = when {
    y < 58 -> 0
    y < 94 && x < 27 -> if(y < 78) 2 else 6
    y < 94 && x >= 53 -> if(y < 78) 3 else 7
    y >= 89 -> if(y < 98) { if (x < 40) 4 else 5 } else { if(x < 40) 8 else 9 }
    else -> 1
}

internal class CharacterAtlas(private val layers: Map<String, IntArray>) {
    fun pixels(slices: List<CharacterSlice>): CharacterPixels {
        val pixels = IntArray(80 * 112)
        val attachments = IntArray(pixels.size)
        for (slice in slices) {
            val name = characterAtlasKeys.getValue(slice.resource)
            val attachment=when {
                "hair" in name || "eyes" in name || "face" in name || "accessory" in name || "_hat_" in name || "_armorhelm_" in name -> 0
                "_back_" in name || "_armorback_" in name -> 1
                "bottom_" in name || "shoes" in name -> -2
                else -> -1
            }
            val rectangles = layers.getValue(name)
            val tint = slice.tint
            for (i in rectangles.indices step 5) {
                val x = rectangles[i]; val y = rectangles[i+1]; val w = rectangles[i+2]; val h = rectangles[i+3]
                var c = rectangles[i+4]
                if (tint != null) c = (c and -0x1000000) or
                    ((((c ushr 16) and 255) * tint.red).toInt() shl 16) or
                    ((((c ushr 8) and 255) * tint.green).toInt() shl 8) or
                    (((c and 255) * tint.blue).toInt())
                for (yy in maxOf(y, slice.hideAbove.toInt()) until y+h) {
                    pixels.fill(c, yy*80+x, yy*80+x+w)
                    for(xx in x until x+w)attachments[yy*80+xx]=when {
                        attachment>=0 -> attachment
                        attachment==-2 -> if(yy<89)1 else if(yy<98) { if(xx<40)4 else 5 } else { if(xx<40)8 else 9 }
                        else -> characterBone(xx,yy)
                    }
                }
            }
        }
        return CharacterPixels(pixels,attachments)
    }
    companion object {
        fun decode(bytes: ByteArray): CharacterAtlas {
            var cursor = 0
            fun u8(): Int { require(cursor < bytes.size) { "Truncated character atlas" }; return bytes[cursor++].toInt() and 255 }
            fun u16() = u8() or (u8() shl 8)
            fun i32() = u16() or (u16() shl 16)
            require(bytes.size >= 6 && bytes.copyOfRange(0,4).decodeToString() == "TCA1")
            cursor = 4
            val count = u16()
            require(count in 1..512)
            val layers = mutableMapOf<String, IntArray>()
            repeat(count) {
                val length = u8()
                require(cursor+length <= bytes.size)
                val name = bytes.copyOfRange(cursor,cursor+length).decodeToString(); cursor += length
                val n = u16()
                require(n <= 8960)
                val rects = IntArray(n*5)
                repeat(n) { r ->
                    val x=u8(); val y=u8(); val w=u8(); val h=u8(); val color=i32()
                    require(w>0 && h>0 && x+w<=80 && y+h<=112)
                    rects[r*5]=x; rects[r*5+1]=y; rects[r*5+2]=w; rects[r*5+3]=h; rects[r*5+4]=color
                }
                require(layers.put(name,rects)==null)
            }
            require(cursor == bytes.size)
            return CharacterAtlas(layers)
        }
    }
}

/** Immutable, interleaved position/normal/color/attachment. Shared across view recreations. */
internal class CharacterMesh(val vertices: FloatArray,val industrial:Boolean=false) {
    val vertexCount get() = vertices.size / 10
    val bytes get() = vertices.size * 4
}

internal object CharacterMeshCache {
    private val mutex = Mutex()
    private var atlas: CharacterAtlas? = null
    private val meshes = linkedMapOf<CharacterAppearance, CharacterMesh>()
    private const val MaximumBytes = 3 * 1024 * 1024

    suspend fun get(appearance: CharacterAppearance): CharacterMesh = withContext(Dispatchers.Default) {
        mutex.withLock {
            meshes.remove(appearance)?.let { meshes[appearance]=it; return@withLock it }
            val source = atlas ?: CharacterAtlas.decode(Res.readBytes("files/character.atlas")).also { atlas=it }
            val mesh = buildIndustrialCharacterMesh(appearance,source)
            while (meshes.isNotEmpty() && (meshes.size>=4 || meshes.values.sumOf { it.bytes }+mesh.bytes>MaximumBytes))
                meshes.remove(meshes.keys.first())
            if (mesh.bytes <= MaximumBytes) meshes[appearance]=mesh
            mesh
        }
    }
    suspend fun trim() { mutex.withLock { meshes.clear(); atlas=null };CharacterPosterCache.trim() }
}

/** Ten rigid attachments, anchored in the source artwork's common coordinates.
 * This is a shallow sculpted pixel relief, with an intentional +/-38 degree turn.
 * Hidden wardrobe pixels and internal side faces are never submitted to the GPU.
 */
internal fun buildCharacterMesh(pixels: IntArray,attachments:IntArray=IntArray(8960){characterBone(it%80,it/80)}): CharacterMesh {
    require(pixels.size == 8960)
    require(attachments.size==8960 && attachments.all{it in 0..9})
    fun bone(x:Int,y:Int) = attachments[y*80+x]
    fun depth(b:Int) = when(b) { 0->5f; 1->3.5f; else->2.5f }
    val values = ArrayList<Float>(80_000)
    fun vertex(x:Float,y:Float,z:Float,nx:Float,ny:Float,nz:Float,c:Int,b:Int) {
        values.add((x-40f)/56f); values.add((112f-y)/56f); values.add(z/56f)
        values.add(nx); values.add(ny); values.add(nz)
        values.add(((c ushr 16) and 255)/255f); values.add(((c ushr 8) and 255)/255f); values.add((c and 255)/255f)
        values.add(b.toFloat())
    }
    fun quad(x:Float,y:Float,w:Float,h:Float,c:Int,b:Int) {
        val z=depth(b)
        vertex(x,y,z,0f,0f,1f,c,b); vertex(x+w,y,z,0f,0f,1f,c,b); vertex(x+w,y+h,z,0f,0f,1f,c,b)
        vertex(x,y,z,0f,0f,1f,c,b); vertex(x+w,y+h,z,0f,0f,1f,c,b); vertex(x,y+h,z,0f,0f,1f,c,b)
    }
    val remaining = pixels.copyOf()
    // Greedy color rectangles instead of one cube or quad per source pixel.
    for(y in 0..111) for(x in 0..79) {
        val c=remaining[y*80+x]; if(c==0) continue
        val b=bone(x,y)
        var w=1
        while(x+w<80 && remaining[y*80+x+w]==c && bone(x+w,y)==b) w++
        var h=1
        while(y+h<112 && (x until x+w).all { remaining[(y+h)*80+it]==c && bone(it,y+h)==b }) h++
        quad(x.toFloat(),y.toFloat(),w.toFloat(),h.toFloat(),c,b)
        for(yy in y until y+h) remaining.fill(0,yy*80+x,yy*80+x+w)
    }
    // Only silhouette/attachment boundaries need thickness. Merge equal runs.
    for(direction in 0..3) for(line in 0 until if(direction<2)80 else 112) {
        val limit=if(direction<2)112 else 80
        var along=0
        fun pixel(t:Int):Int {
            val x=if(direction<2)line else t; val y=if(direction<2)t else line
            val c=pixels[y*80+x]; if(c==0) return 0
            val nx=x+when(direction){0->-1;1->1;else->0}; val ny=y+when(direction){2->-1;3->1;else->0}
            return if(nx !in 0..79 || ny !in 0..111 || pixels[ny*80+nx]==0)c else 0
        }
        while(along<limit) {
            val c=pixel(along); if(c==0){along++;continue}
            val x=if(direction<2)line else along; val y=if(direction<2)along else line; val b=bone(x,y)
            var end=along+1
            while(end<limit && pixel(end)==c && bone(if(direction<2)line else end,if(direction<2)end else line)==b)end++
            val x1=(if(direction<2)line+if(direction==1)1 else 0 else along).toFloat()
            val y1=(if(direction<2)along else line+if(direction==3)1 else 0).toFloat()
            val x2=if(direction<2)x1 else end.toFloat(); val y2=if(direction<2)end.toFloat() else y1
            val z=depth(b); val nx=when(direction){0->-1f;1->1f;else->0f}; val ny=when(direction){2->1f;3->-1f;else->0f}
            vertex(x1,y1,z,nx,ny,0f,c,b);vertex(x2,y2,z,nx,ny,0f,c,b);vertex(x2,y2,-z,nx,ny,0f,c,b)
            vertex(x1,y1,z,nx,ny,0f,c,b);vertex(x2,y2,-z,nx,ny,0f,c,b);vertex(x1,y1,-z,nx,ny,0f,c,b)
            along=end
        }
    }
    return CharacterMesh(values.toFloatArray())
}
