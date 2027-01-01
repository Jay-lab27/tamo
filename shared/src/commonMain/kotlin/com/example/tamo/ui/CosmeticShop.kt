package com.example.tamo.ui

import com.example.tamo.character.*

enum class CosmeticRarity(val label:String){Everyday("Everyday"),Rare("Rare"),Epic("Epic"),Legendary("Legendary")}
data class Cosmetic(val name:String,val category:String,val collection:String,val rarity:CosmeticRarity,val price:Int,val minimumLevel:Int=1,val requiredSessions:Int=0,val description:String,val look:(CharacterAppearance)->CharacterAppearance){val id get()=name}
data class CosmeticPurchase(val itemId:String,val price:Int,val timestamp:Long)
data class CoinBonus(val id:String,val title:String,val coins:Int,val sourceId:String,val timestamp:Long)
enum class PurchaseResult { Purchased,AlreadyOwned,UnknownItem,LevelLocked,TrainingLocked,InsufficientCoins }

val CosmeticCatalog:List<Cosmetic> = buildList {
    fun addItem(name:String,category:String,collection:String,price:Int,level:Int=1,sessions:Int=0,rarity:CosmeticRarity=CosmeticRarity.Everyday,description:String,look:(CharacterAppearance)->CharacterAppearance){add(Cosmetic(name,category,collection,rarity,price,level,sessions,description,look))}
    fun top(name:String,style:ShopTop,price:Int,collection:String="Streetwear",level:Int=1,rarity:CosmeticRarity=CosmeticRarity.Everyday)=addItem(name,"Tops",collection,price,level,rarity=rarity,description="A detailed, separately equippable top. Keeps your hairstyle, skin tone and accessories."){it.copy(costume=CostumeStyle.None,shopTop=style)}
    top("Signal training tee",ShopTop.SignalTee,100,"Sport")
    top("Slate track jacket",ShopTop.SlateTrack,180,"Sport")
    top("Stone warm-up hoodie",ShopTop.StoneHood,160)
    top("Level 10 edition",ShopTop.LevelTen,900,"Champions",10,CosmeticRarity.Legendary)
    top("Midnight varsity jacket",ShopTop.Varsity,200)
    top("Court captain jersey",ShopTop.Jersey,150,"Sport")
    top("Volt technical shell",ShopTop.Tech,360,"Cyber",3,CosmeticRarity.Rare)
    top("Indigo denim jacket",ShopTop.Denim,180)
    top("Glacier puffer jacket",ShopTop.Puffer,280,"Winter",2,CosmeticRarity.Rare)
    top("Campfire flannel",ShopTop.Flannel,170,"Adventure")
    top("Dragon embroidered jacket",ShopTop.Dragon,650,"Adventure",5,CosmeticRarity.Epic)
    top("Nordic knit sweater",ShopTop.Knit,220,"Christmas",2,CosmeticRarity.Rare)
    fun bottom(name:String,style:ShopBottom,price:Int,collection:String,level:Int=1)=addItem(name,"Bottoms",collection,price,level,description="Distinct pocket, trim or fabric details. Replaces the bottom slot; can be mixed with shop tops."){it.copy(costume=CostumeStyle.None,shopBottom=style)}
    bottom("Burgundy runner",ShopBottom.Burgundy,100,"Sport")
    bottom("Utility cargo pants",ShopBottom.Cargo,150,"Streetwear")
    bottom("Velocity track pants",ShopBottom.Racing,140,"Sport")
    bottom("Guardian armored trousers",ShopBottom.Armored,320,"Adventure",3)
    bottom("Winter knit leggings",ShopBottom.Winter,180,"Winter")
    bottom("Nebula joggers",ShopBottom.Galaxy,380,"Space",4)
    fun shoes(name:String,style:ShopShoes,price:Int,collection:String,level:Int=1)=addItem(name,"Shoes",collection,price,level,description="A new shoe silhouette and detail layer, visible with free clothing or costumes."){it.copy(shopShoes=style)}
    shoes("Chalk trainers",ShopShoes.Chalk,90,"Sport")
    shoes("Retro high-tops",ShopShoes.HighTops,140,"Streetwear")
    shoes("Velocity runners",ShopShoes.Runner,160,"Sport")
    shoes("Expedition boots",ShopShoes.Boots,220,"Adventure",2)
    shoes("Ember sneakers",ShopShoes.Flame,420,"Champions",4)
    shoes("Crystal step sneakers",ShopShoes.Crystal,600,"Space",6)
    fun hat(name:String,style:Headwear,price:Int,collection:String,level:Int=1)=addItem(name,"Headwear",collection,price,level,description="Mix this headwear with your own hair and outfit. Custom headwear replaces a costume's matching hat."){it.copy(headwear=style)}
    hat("Signal headband",Headwear.SignalBand,60,"Sport")
    hat("Ribbed charcoal beanie",Headwear.Beanie,80,"Streetwear")
    hat("Track club cap",Headwear.Cap,90,"Sport")
    hat("Sandstone bucket hat",Headwear.Bucket,100,"Streetwear")
    hat("Classic Santa hat",Headwear.Santa,100,"Christmas")
    hat("Workshop elf hat",Headwear.Elf,120,"Christmas")
    hat("Midnight witch hat",Headwear.Witch,180,"Halloween",2)
    hat("Pumpkin festival hat",Headwear.Pumpkin,150,"Halloween")
    hat("Stargazer wizard hat",Headwear.Wizard,240,"Adventure",3)
    hat("Sovereign crown",Headwear.Crown,750,"Champions",8)
    hat("Velvet cat ears",Headwear.CatEars,130,"Halloween")
    hat("Winter antlers",Headwear.Antlers,150,"Christmas")
    hat("Orbital helmet",Headwear.Space,320,"Space",3)
    hat("Captain's tricorn",Headwear.Pirate,190,"Adventure",2)
    hat("Victor's laurel",Headwear.Laurel,500,"Champions",6)
    fun face(name:String,style:FaceWear,price:Int,collection:String,level:Int=1)=addItem(name,"Accessories",collection,price,level,description="A separate face accessory. Equipping it replaces free glasses or a headband, without changing your face."){it.copy(faceWear=style,accessory=CharacterAccessory.None)}
    face("Studio glasses",FaceWear.Studio,80,"Streetwear")
    face("Round brass frames",FaceWear.RoundFrames,90,"Streetwear")
    face("After-hours shades",FaceWear.Shades,110,"Streetwear")
    face("Starlight party glasses",FaceWear.StarShades,160,"Christmas")
    face("Holographic visor",FaceWear.Visor,360,"Cyber",3)
    face("Masquerade eye mask",FaceWear.Masquerade,190,"Halloween",2)
    face("Clockwork monocle",FaceWear.Monocle,240,"Adventure",3)
    fun back(name:String,style:BackWear,price:Int,collection:String,level:Int=1,rarity:CosmeticRarity=CosmeticRarity.Rare)=addItem(name,"Back pieces",collection,price,level,rarity=rarity,description="A layered back piece. Wear it with any character and keep your existing clothes."){it.copy(backWear=style)}
    back("Crimson hero cape",BackWear.Cape,420,"Adventure",3)
    back("Twilight bat wings",BackWear.BatWings,650,"Halloween",5,CosmeticRarity.Epic)
    back("Dawn feather wings",BackWear.AngelWings,900,"Champions",7,CosmeticRarity.Epic)
    back("Orbital jetpack",BackWear.Jetpack,700,"Space",5,CosmeticRarity.Epic)
    back("Ronin's sheathed blade",BackWear.Katana,450,"Adventure",4)
    back("Summit trail pack",BackWear.Backpack,260,"Adventure",2)
    fun aura(name:String,style:CharacterAura,price:Int,level:Int,sessions:Int)=addItem(name,"Auras","Champions",price,level,sessions,CosmeticRarity.Legendary,"A subtle pixel effect behind your character. A visual achievement only; it never changes training performance."){it.copy(aura=style)}
    aura("Ember resolve",CharacterAura.Ember,1100,7,10)
    aura("Frost focus",CharacterAura.Frost,1100,7,10)
    aura("Volt surge",CharacterAura.Volt,1400,8,25)
    aura("Starlight orbit",CharacterAura.Starlight,1600,9,25)
    aura("Champion's radiance",CharacterAura.Champion,2200,12,50)
    fun costume(name:String,style:CostumeStyle,collection:String,price:Int,level:Int=2,sessions:Int=0,rarity:CosmeticRarity=CosmeticRarity.Rare)=addItem(name,"Costumes",collection,price,level,sessions,rarity,"A coordinated full costume with its matching headwear where shown. Separate tops or bottoms replace the costume; shoes, face accessories, back pieces and auras can be mixed."){it.copy(costume=style,shopTop=ShopTop.None,shopBottom=ShopBottom.None,shopShoes=ShopShoes.None,headwear=Headwear.None)}
    costume("Santa's training suit",CostumeStyle.Santa,"Christmas",360)
    costume("Workshop elf",CostumeStyle.Elf,"Christmas",400)
    costume("Snow expedition parka",CostumeStyle.SnowParka,"Winter",450,3)
    costume("Gingerbread champion",CostumeStyle.Gingerbread,"Christmas",520,3,rarity=CosmeticRarity.Epic)
    costume("Midnight vampire",CostumeStyle.Vampire,"Halloween",500,3)
    costume("Moonlit witch",CostumeStyle.Witch,"Halloween",560,4)
    costume("Skeleton training suit",CostumeStyle.Skeleton,"Halloween",420,2)
    costume("Pumpkin patch keeper",CostumeStyle.Pumpkin,"Halloween",480,3)
    costume("Stargazer mage",CostumeStyle.Wizard,"Adventure",700,5,rarity=CosmeticRarity.Epic)
    costume("Iron guardian",CostumeStyle.Knight,"Adventure",800,6,10,CosmeticRarity.Epic)
    costume("Shadow runner",CostumeStyle.Ninja,"Adventure",650,4,rarity=CosmeticRarity.Epic)
    costume("Crimson ronin",CostumeStyle.Samurai,"Adventure",900,6,10,CosmeticRarity.Epic)
    costume("Orbital explorer",CostumeStyle.Astronaut,"Space",720,5,rarity=CosmeticRarity.Epic)
    costume("Starfleet pilot",CostumeStyle.SpacePilot,"Space",580,4)
    costume("Seven-seas captain",CostumeStyle.Pirate,"Adventure",600,4)
    costume("City detective",CostumeStyle.Detective,"Streetwear",380,2)
    costume("Community medic",CostumeStyle.Medic,"Everyday heroes",320,2)
    costume("Fire-rescue crew",CostumeStyle.Firefighter,"Everyday heroes",460,3)
    costume("Neon circuit runner",CostumeStyle.CyberRunner,"Cyber",1000,7,10,CosmeticRarity.Epic)
    costume("TAMO champion armor",CostumeStyle.Champion,"Champions",1800,10,25,CosmeticRarity.Legendary)
    fun armor(name:String,style:CostumeStyle,price:Int,level:Int,sessions:Int,rarity:CosmeticRarity,story:String)=addItem(name,"Costumes","Darkforge",price,level,sessions,rarity,
        "$story Full plate-and-cloth set with a matching helm and cloak. Helmet visibility is optional; all parts are cosmetic."){
        it.copy(costume=style,shopTop=ShopTop.None,shopBottom=ShopBottom.None,shopShoes=ShopShoes.None,headwear=Headwear.None,helmetVisible=true)
    }
    armor("Ashen Warden",CostumeStyle.AshenWarden,600,3,0,CosmeticRarity.Rare,"Scorched iron, copper rivets and a torn ember-red mantle. A weathered guardian's first oath.")
    armor("Briar Exile",CostumeStyle.BriarExile,800,4,0,CosmeticRarity.Epic,"Moss-dark steel, overlapping scales and a ragged woodland cloak. A wanderer beyond the old gates.")
    armor("Cathedral Sentinel",CostumeStyle.CathedralSentinel,1050,6,10,CosmeticRarity.Epic,"Pale fluted plate, brass edging and a long ivory tabard. Built for the silent watch.")
    armor("Duskbound Ronin",CostumeStyle.DuskRonin,1200,7,10,CosmeticRarity.Epic,"Blackened lamellar, oxblood bindings and a split waist guard. Every plate carries the journey.")
    armor("Frostgrave Knight",CostumeStyle.Frostgrave,1500,8,25,CosmeticRarity.Legendary,"Frost-blue steel, a fur-lined collar and a storm-worn cape. A cold light along each battered edge.")
    armor("Dawnrelic Sovereign",CostumeStyle.Dawnrelic,2000,10,25,CosmeticRarity.Legendary,"Antique gilding, a broken sun crest and an indigo mantle. An endgame look earned over time.")
    addItem("Rusted greathelm","Headwear","Darkforge",220,2,description="A riveted closed helm with a narrow visor and weathered copper edges. Mix with any outfit."){it.copy(headwear=Headwear.RustedHelm)}
    addItem("Veiled pilgrim hood","Headwear","Darkforge",180,2,description="A frayed charcoal hood with a deep opening that keeps your face visible."){it.copy(headwear=Headwear.PilgrimHood)}
    addItem("Hollow iron circlet","Headwear","Darkforge",320,3,rarity=CosmeticRarity.Rare,description="A broken iron band with a small amber stone; your chosen hair stays visible."){it.copy(headwear=Headwear.HollowCirclet)}
    addItem("Cinder torn mantle","Back pieces","Darkforge",300,3,rarity=CosmeticRarity.Rare,description="A broad, charred crimson mantle with split tails and ember stitching."){it.copy(backWear=BackWear.CinderMantle)}
    addItem("Moss pilgrim cloak","Back pieces","Darkforge",360,3,rarity=CosmeticRarity.Rare,description="A weathered olive cloak with a layered shoulder yoke and uneven hem."){it.copy(backWear=BackWear.MossCloak)}
    addItem("Ivory oath cape","Back pieces","Darkforge",450,4,rarity=CosmeticRarity.Epic,description="An ivory ceremonial cape, lined in blue-grey and finished with old brass trim."){it.copy(backWear=BackWear.IvoryCape)}
    addItem("Ashfall embers","Auras","Darkforge",1300,7,10,CosmeticRarity.Legendary,"A quiet drift of copper sparks and grey ash around your companion."){it.copy(aura=CharacterAura.Ashfall)}
    addItem("Pale wisp ring","Auras","Darkforge",1700,9,25,CosmeticRarity.Legendary,"Pale blue wisps rise from a broken ground ring. A subtle effect behind your character."){it.copy(aura=CharacterAura.Wisp)}

    fun maharlika(name:String,style:CostumeStyle,price:Int,level:Int,sessions:Int,rarity:CosmeticRarity,story:String)=addItem(name,"Costumes","Maharlika",price,level,sessions,rarity,
        "$story Distinct male and female regional cuts with matching headwear and back regalia. Headgear visibility is optional; all pieces are cosmetic."){
        it.copy(costume=style,shopTop=ShopTop.None,shopBottom=ShopBottom.None,shopShoes=ShopShoes.None,headwear=Headwear.None,helmetVisible=true)
    }
    maharlika("Visayan Pintado",CostumeStyle.VisayanPintado,420,1,0,CosmeticRarity.Everyday,"Boxer Codex batok ink and checkered patadyong weave with a piña kimona or open badu war vest.")
    maharlika("Highland Kalasag",CostumeStyle.HighlandKalasag,640,3,0,CosmeticRarity.Rare,"Cordillera backstrap crimson weave, Kalinga feathered crest or bongol beads, and a hardwood kalasag.")
    maharlika("Tagalog Maginoo",CostumeStyle.TagalogMaginoo,780,4,0,CosmeticRarity.Rare,"Boxer Codex red-gold baro and loose indigo salawal paired with a creamy jusi bolero, tapis and gold comb.")
    maharlika("Lanao Langkit",CostumeStyle.LanaoLangkit,1050,6,10,CosmeticRarity.Epic,"Mariga warrior crimson and deep plum silk with emerald langkit tapestry, okir trim and kampilan scabbard.")
    maharlika("Dreamweaver T'nalak",CostumeStyle.TboliDreamweaver,1200,7,10,CosmeticRarity.Epic,"Sacred tri-color abaca ikat of Lake Sebu with obsidian geometric patterns, seed-bead bib and brass suwat.")
    maharlika("Lakan Bukang-Liwayway",CostumeStyle.LakanBukangLiwayway,1950,10,25,CosmeticRarity.Legendary,"Hammered solar gold karap cuirass, panolong pauldrons, crimson tapis and an eight-rayed sinag diadem.")
    addItem("Crimson putong","Headwear","Maharlika",180,1,rarity=CosmeticRarity.Everyday,description="Hand-knotted scarlet and gold warrior headcloth worn low above the brow so your hairstyle stays visible."){it.copy(headwear=Headwear.PutongCrimson)}
    addItem("Pis siyabit headwrap","Headwear","Maharlika",320,3,rarity=CosmeticRarity.Rare,description="Tausug-inspired geometric tapestry cloth folded into a ceremonial warrior turban."){it.copy(headwear=Headwear.PisSiyabit)}
    addItem("Gilded sinag diadem","Headwear","Maharlika",540,6,rarity=CosmeticRarity.Epic,description="Pre-colonial hammered-gold sun-ray fillet set with a central carnelian cabochon."){it.copy(headwear=Headwear.SinagCrown)}
    addItem("Woven anahaw sandals","Shoes","Maharlika",160,1,rarity=CosmeticRarity.Everyday,description="Braided abaca-and-leather warrior sandals laced across the ankle; fits free clothes and costumes."){it.copy(shopShoes=ShopShoes.Sandals)}
    addItem("Alampay weaver shawl","Back pieces","Maharlika",320,2,rarity=CosmeticRarity.Rare,description="Scarlet-and-gold handwoven ceremonial shoulder shawl framing both arms with split trailing hems."){it.copy(backWear=BackWear.Alampay)}
    addItem("Carved kalasag shield","Back pieces","Maharlika",380,3,rarity=CosmeticRarity.Rare,description="Elongated Philippine hardwood war shield inlaid with pale ivory okir patterns slung across the back."){it.copy(backWear=BackWear.Kalasag)}
    addItem("Kampilan warblade","Back pieces","Maharlika",580,5,rarity=CosmeticRarity.Epic,description="Long single-edged Maranao blade with its signature bifurcated hilt and crimson tuft sheathed behind the torso."){it.copy(backWear=BackWear.Kampilan)}
    addItem("Alitaptap grove","Auras","Maharlika",950,5,10,CosmeticRarity.Epic,"Warm enchanted balete fireflies and amber motes drifting softly behind your hero."){it.copy(aura=CharacterAura.Fireflies)}
    addItem("Sinag ng Bathala","Auras","Maharlika",1800,10,25,CosmeticRarity.Legendary,"Rotating eight-rayed pre-colonial solar mandala halo and golden incense sparks behind your character."){it.copy(aura=CharacterAura.Sinag)}

}
val ShopCategories=listOf("All","Costumes","Tops","Bottoms","Shoes","Headwear","Accessories","Back pieces","Auras")
val ShopCollections=CosmeticCatalog.map{it.collection}.distinct()
fun findCosmetic(id:String)=CosmeticCatalog.find{it.id==id}
fun Cosmetic.equipped(a:CharacterAppearance):Boolean{val b=look(a);return when(category){"Costumes"->a.costume==b.costume;"Tops"->a.costume==CostumeStyle.None&&a.shopTop==b.shopTop;"Bottoms"->a.costume==CostumeStyle.None&&a.shopBottom==b.shopBottom;"Shoes"->a.shopShoes==b.shopShoes;"Headwear"->a.headwear==b.headwear;"Accessories"->a.faceWear==b.faceWear;"Back pieces"->a.backWear==b.backWear;else->a.aura==b.aura}}
fun PrototypeState.qualifiedWorkouts()=savedWorkouts.filter{w->w.duration>=300&&w.sets.entries.sumOf{(name,rows)->val e=exercises.find{it.name==name};rows.count{it.done&&it.kind==SetKind.Working&&e?.purpose()==ExercisePurpose.Strength&&it.validFor(e)}}>=3}
fun PrototypeState.trainingSessionCount()=qualifiedWorkouts().size+savedActivities.count{it.duration>=600}
fun PrototypeState.purchaseCosmetic(id:String):PurchaseResult {
    val item=findCosmetic(id)?:return PurchaseResult.UnknownItem
    if(id in owned)return PurchaseResult.AlreadyOwned
    if(level<item.minimumLevel)return PurchaseResult.LevelLocked
    if(trainingSessionCount()<item.requiredSessions)return PurchaseResult.TrainingLocked
    if(coins<item.price)return PurchaseResult.InsufficientCoins
    coins-=item.price;owned.add(id);wishlist.remove(id);if(savingFor==id)savingFor="";purchases.add(CosmeticPurchase(id,item.price,epochMillis()));evaluateAchievements(id);return PurchaseResult.Purchased
}
fun PrototypeState.equipCosmetic(id:String):Boolean {val item=findCosmetic(id)?:return false;if(id !in owned)return false;appearance=item.look(appearance);return true}
fun PrototypeState.unequipCosmetic(id:String):Boolean {
    val item=findCosmetic(id)?:return false
    if(id !in owned||!item.equipped(appearance))return false
    appearance=when(item.category){
        "Costumes"->appearance.copy(costume=CostumeStyle.None)
        "Tops"->appearance.copy(shopTop=ShopTop.None)
        "Bottoms"->appearance.copy(shopBottom=ShopBottom.None)
        "Shoes"->appearance.copy(shopShoes=ShopShoes.None)
        "Headwear"->appearance.copy(headwear=Headwear.None)
        "Accessories"->appearance.copy(faceWear=FaceWear.None)
        "Back pieces"->appearance.copy(backWear=BackWear.None)
        else->appearance.copy(aura=CharacterAura.None)
    }
    return true
}
fun PrototypeState.sanitizeOwnedLook(a:CharacterAppearance):CharacterAppearance {
    val looks=owned.mapNotNull(::findCosmetic).map{it.look(CharacterAppearance.starter(a.type))}
    return a.copy(costume=a.costume.takeIf{v->v==CostumeStyle.None||looks.any{it.costume==v}}?:CostumeStyle.None,
        shopTop=a.shopTop.takeIf{v->v==ShopTop.None||looks.any{it.shopTop==v}}?:ShopTop.None,
        shopBottom=a.shopBottom.takeIf{v->v==ShopBottom.None||looks.any{it.shopBottom==v}}?:ShopBottom.None,
        shopShoes=a.shopShoes.takeIf{v->v==ShopShoes.None||looks.any{it.shopShoes==v}}?:ShopShoes.None,
        headwear=a.headwear.takeIf{v->v==Headwear.None||looks.any{it.headwear==v}}?:Headwear.None,
        faceWear=a.faceWear.takeIf{v->v==FaceWear.None||looks.any{it.faceWear==v}}?:FaceWear.None,
        backWear=a.backWear.takeIf{v->v==BackWear.None||looks.any{it.backWear==v}}?:BackWear.None,
        aura=a.aura.takeIf{v->v==CharacterAura.None||looks.any{it.aura==v}}?:CharacterAura.None)
}
val TrainingMilestones=listOf(3 to 50,10 to 100,25 to 250,50 to 500,100 to 1000)
fun PrototypeState.grantTrainingBonuses(sourceId:String){
    fun grant(id:String,title:String,value:Int){if(coinBonuses.none{it.id==id}){coinBonuses.add(CoinBonus(id,title,value,sourceId,epochMillis()));coins+=value}}
    val day=localDay();val w=qualifiedWorkouts().find{it.id==sourceId};val a=savedActivities.find{it.id==sourceId&&it.duration>=600}
    if((w!=null&&localDay(w.timestamp)==day)||(a!=null&&localDay(a.timestamp)==day))grant("day:$day","Daily training bonus",20)
    val count=trainingSessionCount();TrainingMilestones.forEach{(target,reward)->if(count>=target)grant("sessions:$target","$target training sessions",reward)}
}
