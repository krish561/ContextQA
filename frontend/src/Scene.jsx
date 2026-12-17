import React from "react";

// Layered cut-paper landscape. Keep the illustration deterministic across renders.
function Frond({ x, y, s = 1, a = 0, color }) {
  return (
    <g transform={`translate(${x} ${y}) rotate(${a}) scale(${s})`} fill={color}>
      <path d="M0 0Q-9-55 4-113" stroke={color} strokeWidth="2" fill="none" />
      {Array.from({ length: 6 }, (_, i) => (
        <g
          key={i}
          transform={`translate(${(i - 3) ** 2 * 0.43 - 4} ${-14 - i * 16}) scale(${1 - i * 0.07})`}
        >
          <path d="M0 0Q-29-3-32-27Q-5-24 0 0M0-6Q5-30 33-35Q29-13 0-6" />
        </g>
      ))}
      <path d="M3-99Q-6-117 11-138Q21-115 3-99" />
    </g>
  );
}
export default function Scene() {
  return (
    <svg aria-hidden="true" className="scene" viewBox="0 0 700 280">
      <defs>
        <linearGradient id="fade">
          <stop stopColor="white" stopOpacity="0" />
          <stop offset=".27" stopColor="white" />
        </linearGradient>
        <mask id="edge">
          <rect width="700" height="280" fill="url(#fade)" />
        </mask>
        <pattern
          id="lines"
          width="5"
          height="5"
          patternUnits="userSpaceOnUse"
          patternTransform="rotate(33)"
        >
          <path d="M0 0V5" stroke="#fcf7d5" opacity=".45" />
        </pattern>
      </defs>
      <g mask="url(#edge)">
        <circle cx="453" cy="102" r="69" fill="#f4c678" />
        <path
          d="M0 167Q87 183 206 128T406 145Q490 185 586 121T730 106V290H0"
          fill="#c0d3b3"
        />
        <path d="M0 208Q149 113 316 170T549 157T730 131V290H0" fill="#9bb899" />
        <path
          d="M0 208Q149 113 316 170T549 157T730 131V290H0"
          fill="url(#lines)"
        />
        {[175, 197, 211, 477, 500, 526, 556, 596].map((x, i) => (
          <path
            key={x}
            transform={`translate(${x} 208) scale(${0.55 + ((i * 31) % 7) / 12})`}
            fill="#54866e"
            d="M-16 0Q-28-48 0-121Q25-41 13 0Z"
          />
        ))}
        <path fill="#739e77" d="M0 240Q202 141 375 195T700 144V280H0" />
        <g stroke="#305e50" strokeWidth="2.4" strokeLinejoin="round">
          <path fill="#fcf3d8" d="M236 222V143L318 86H415L477 143V222Z" />
          <path fill="#dae6d6" d="M318 86L384 143H477L415 86Z" />
          <path fill="#90b6a1" d="M384 143H477V222H384Z" />
          <path fill="#e6eddb" d="M236 143L318 86L384 143V222H236Z" />
          <path
            fill="none"
            d="M236 143H477M236 169H477M318 86V143M263 123V222M288 107V222M342 107V222M363 125V222M341 86L406 143V222M365 86L429 143V222M390 86L454 143V222M318 86V73"
          />
          <path fill="#38695a" d="M294 222V174A21 21 0 0 1 336 174V222Z" />
          <path d="M315 154V220M294 178H336" stroke="#bcd6b6" />
        </g>
        <g fill="none" stroke="#31594d" strokeWidth="2" strokeLinecap="round">
          <path d="M225 72q8-2 13 6q2-9 12-10m-70 33q7-2 11 4q3-7 10-8m51-51q7-1 11 5q2-6 9-7" />
        </g>
        <path d="M0 284Q120 176 316 218Q514 159 700 227V290Z" fill="#467a60" />
        <path
          d="M301 216Q238 234 329 248Q390 261 269 285H397Q467 245 346 237Q290 229 329 216Z"
          fill="#f6e5b9"
        />
        <path d="M390 285Q534 189 700 185V290" fill="#235545" />
        {[
          [627, 243, 1.7, 22, "#386d51"],
          [694, 235, 1.65, -9, "#214f41"],
          [600, 286, 1.5, -32, "#668b53"],
          [698, 298, 1.5, -42, "#9db46c"],
          [551, 309, 1.1, -51, "#143f37"],
          [174, 300, 1.15, -33, "#2c614b"],
          [176, 292, 1, 26, "#89a960"],
          [102, 304, 1.2, -22, "#729a67"],
          [228, 298, 0.66, 14, "#214f41"],
        ].map(([x, y, s, a, color]) => (
          <Frond key={x} {...{ x, y, s, a, color }} />
        ))}
        {[155, 204, 491, 537, 625, 664].map((x, i) => (
          <g key={x} transform={`translate(${x} ${250 - ((i * 23) % 51)})`}>
            <path stroke="#d1dba8" fill="none" d="M0 0Q12 25 3 90" />
            {[0, 72, 144, 216, 288].map((a) => (
              <ellipse
                key={a}
                transform={`rotate(${a})`}
                cy="-6"
                rx="4"
                ry="6"
                fill={i % 2 ? "#ffd389" : "#fff6db"}
              />
            ))}
            <circle r="3" fill="#cb7839" />
          </g>
        ))}
      </g>
    </svg>
  );
}
