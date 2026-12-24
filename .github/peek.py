import glob, os, zipfile, re, pathlib
home = os.path.expanduser("~")
jars = [p for r in (home + "/.gradle", ".gradle") for p in glob.glob(r + "/**/*minecraft*.jar", recursive=True) + glob.glob(r + "/**/fabric-rendering-v1*sources*.jar", recursive=True)]
print("\n".join(sorted(jars)))
want = re.compile(r"(client/gui/(Gui|GuiGraphics|Font)|client/gui/screens/(TitleScreen|PauseScreen|Screen|LoadingOverlay|ConnectScreen|Overlay|LevelLoadingScreen|GenericMessageScreen)|client/gui/render/|client/gui/components/(Button|AbstractWidget|AbstractButton|LogoRenderer|SplashRenderer|SpriteIconButton)|client/renderer/(GameRenderer|Post|CubeMap|Panorama|RenderPipelines|LevelTargetBundle|PostChain|Lightmap|LightTexture|MultiBufferSource|SubmitNode|PictureInPicture)|client/renderer/rendertype|client/renderer/entity/(LivingEntityRenderer|EntityRenderer|EntityRenderDispatcher)|client/(KeyMapping|Minecraft|Camera|Options)[.]|client/sounds/MusicManager|client/MouseHandler|client/KeyboardHandler|network/chat/(Style|FontDescription)|client/gui/screens/(options/OptionsScreen|multiplayer/JoinMultiplayerScreen|worldselection/SelectWorldScreen|social/)|client/gui/components/(EditBox|ObjectSelectionList|events/)|client/input/|client/renderer/(ScreenEffectRenderer|LevelRenderer|GuiElement)|client/renderer/blockentity/BlockEntityRenderDispatcher|client/multiplayer/(ServerList|ClientLevel)|client/gui/navigation/ScreenRectangle|client/renderer/texture/(SimpleTexture|TextureContents|AbstractTexture)|client/ResourceLoadStateTracker|client/main/|blaze3d/platform/Lighting|client/multiplayer/ServerData|sounds/Musics?[.]|fabricmc/fabric/.*(gui|Gui|Special|HudElement|Screen))")
out = zipfile.ZipFile("peek.zip", "w", zipfile.ZIP_DEFLATED); seen = set()
for j in jars:
    try: z = zipfile.ZipFile(j)
    except Exception: continue
    for n in z.namelist():
        if n in seen: continue
        if n.endswith(".java") and want.search(n) or n.startswith(("assets/minecraft/post_effect/", "assets/minecraft/shaders/post/", "assets/minecraft/shaders/core/", "assets/minecraft/shaders/include/")): seen.add(n); out.writestr(n, z.read(n))
out.close(); print(len(seen), "files")
