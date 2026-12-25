import React from "react";
import {
  AbsoluteFill,
  Composition,
  Easing,
  Img,
  OffthreadVideo,
  Sequence,
  interpolate,
  registerRoot,
  staticFile,
  useCurrentFrame,
} from "remotion";

// Play preview video: it autoplays muted, so every scene carries its point in text and motion.
const FPS = 30;
const W = 1920;
const H = 1080;
const BG = "#15151C"; // app launcher background
const ACCENT = "#FFA062";
const SCREEN_H = 940;
const SCREEN_W = Math.round((SCREEN_H * 1080) / 2400); // aspect ratio of the footage and stills

// key: footage/<key>.mp4 when render.sh found it, else stills/<key>.png. Viewers skip fast, so
// a scene lasts 3.5 s and cuts with a 0.3 s slide.
const SCENE = 105;
const CUT = 9;
const SCENES = [
  {key: "joystick", title: ["Walk *anywhere*", "from your sofa"]},
  {key: "route", title: ["Save and replay", "your *favorite routes*"]},
  {key: "widget", title: ["Control your location", "from *any app*"]},
  {key: "favorites", title: ["Jump back to", "*saved places*"]},
];
const END_FRAMES = 75;
const TOTAL = SCENES.length * SCENE + END_FRAMES;

const ease = Easing.bezier(0.2, 0.8, 0.2, 1);
const ramp = (f, a, b) => interpolate(f, [a, b], [0, 1], {easing: ease, extrapolateLeft: "clamp", extrapolateRight: "clamp"});
const sans = {fontFamily: "Helvetica Neue, Helvetica, Arial, sans-serif", fontWeight: 700};
const fill = {width: SCREEN_W, height: SCREEN_H};

const Screen = ({scene, footage}) => {
  if (footage[scene.key]) {
    return <OffthreadVideo muted src={staticFile(`footage/${scene.key}.mp4`)} style={{...fill, objectFit: "cover"}} />;
  }
  return <Img src={staticFile(`stills/${scene.key}.png`)} style={fill} />;
};

const Phone = ({children}) => (
  <div
    style={{
      position: "absolute",
      right: 260,
      top: (H - SCREEN_H) / 2 - 14,
      padding: 14,
      borderRadius: 64,
      background: "#05050A",
      boxShadow: "0 30px 80px rgba(0,0,0,0.55), 0 0 0 2px #2c2c36",
    }}
  >
    <div style={{...fill, position: "relative", borderRadius: 50, overflow: "hidden", background: "#000"}}>{children}</div>
  </div>
);

const Line = ({text}) => (
  <div style={{fontSize: 92, color: "#fff", lineHeight: 1.12}}>
    {text.split("*").map((part, i) => (i % 2 ? <span key={i} style={{color: ACCENT}}>{part}</span> : part))}
  </div>
);

// Each scene after the first slides in over the previous one.
const Slide = ({children, instant}) => {
  const f = useCurrentFrame();
  const enter = instant ? 1 : ramp(f, 0, CUT);
  return <AbsoluteFill style={{background: BG, transform: `translateX(${(1 - enter) * W}px)`}}>{children}</AbsoluteFill>;
};

const Scene = ({scene, footage}) => (
  <AbsoluteFill style={{background: `radial-gradient(circle at 70% 50%, #24242f 0%, ${BG} 60%)`}}>
    <div style={{position: "absolute", left: 200, top: 380, ...sans}}>
      {scene.title.map((t) => (
        <Line key={t} text={t} />
      ))}
    </div>
    <Phone>
      <Screen scene={scene} footage={footage} />
    </Phone>
  </AbsoluteFill>
);

const EndCard = () => {
  const f = useCurrentFrame();
  const a = ramp(f, 0, CUT);
  const b = ramp(f, 6, 6 + CUT);
  const c = ramp(f, 12, 12 + CUT);
  return (
    <AbsoluteFill style={{alignItems: "center", justifyContent: "center", ...sans}}>
      <Img src={staticFile("stills/icon.png")} style={{width: 200, height: 200, borderRadius: 46, opacity: a}} />
      <div style={{fontSize: 64, color: "#fff", marginTop: 36, opacity: a}}>locationjoystick</div>
      <div style={{fontSize: 76, color: ACCENT, marginTop: 40, opacity: b}}>No root needed. No ads.</div>
      <div style={{fontSize: 40, color: "#c8c3be", marginTop: 34, opacity: c, fontWeight: 500}}>Free on Google Play</div>
    </AbsoluteFill>
  );
};

const Preview = ({footage}) => (
  <AbsoluteFill style={{background: BG}}>
    {SCENES.map((scene, i) => (
      <Sequence key={scene.key} from={i * SCENE} durationInFrames={SCENE + CUT}>
        <Slide instant={i === 0}>
          <Scene scene={scene} footage={footage} />
        </Slide>
      </Sequence>
    ))}
    <Sequence from={SCENES.length * SCENE}>
      <Slide>
        <EndCard />
      </Slide>
    </Sequence>
  </AbsoluteFill>
);

registerRoot(() => (
  <Composition
    id="Preview"
    component={Preview}
    durationInFrames={TOTAL}
    fps={FPS}
    width={W}
    height={H}
    defaultProps={{footage: {joystick: false, route: false, widget: false, favorites: false}}}
  />
));
