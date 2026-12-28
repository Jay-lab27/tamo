plugins {
    id("com.android.asset-pack")
}

assetPack {
    packName = "tamo_ai_pack"
    dynamicDelivery {
        deliveryType = "install-time"
    }
}
