import React, { useState, useEffect, useRef } from "react";
import { createRoot } from "react-dom/client";
import {
  Sprout,
  Leaf,
  Search,
  MessagesSquare,
  Plus,
  UploadCloud,
  ArrowUpRight,
  ArrowLeft,
  Trash2,
  ArrowRight,
  FileText,
  X,
  ChevronRight,
  RefreshCw,
  LoaderCircle,
  BookOpen,
} from "lucide-react";
import "@fontsource-variable/dm-sans";
import "@fontsource/newsreader/latin-400.css";
import "./style.css";
import Scene from "./Scene";
import ContextPreview from "./ContextPreview";

async function api(path, options) {
  const r = await fetch("/api/" + path, options);
  if (r.status === 204) return;
  const data = await r.json().catch(() => null);
  if (!r.ok || data === null)
    throw Error(
      data?.detail ||
        "Cannot reach the local backend. Check that it is running.",
    );
  return data;
}
const date = (s) =>
  new Date(s).toLocaleDateString("en", {
    month: "short",
    day: "numeric",
    year: "numeric",
  });
const status = { grown: "Ready", germinating: "Processing", failed: "Failed" };
function Modal({ close, children }) {
  const ref = useRef(null);
  useEffect(() => {
    ref.current.showModal();
  }, []);
  return (
    <dialog
      ref={ref}
      onCancel={(e) => {
        e.preventDefault();
        close();
      }}
    >
      <button className="icon close" aria-label="Close" onClick={close}>
        <X />
      </button>
      {children}
    </dialog>
  );
}
function Upload({ initial, close, done }) {
  const [file, setFile] = useState(initial),
    [title, setTitle] = useState(initial?.name.replace(/\.pdf$/i, "") || ""),
    [busy, setBusy] = useState(false),
    [error, setError] = useState("");
  async function submit(e) {
    e.preventDefault();
    if (
      !file ||
      !file.name.toLowerCase().endsWith(".pdf") ||
      !file.size ||
      file.size > 50 * 1024 ** 2
    )
      return setError("Select a nonempty PDF up to 50 MB.");
    setBusy(true);
    setError("");
    const form = new FormData();
    form.append("file", file);
    form.append("title", title.trim());
    try {
      const run = await api("documents/upload", { method: "POST", body: form });
      done(run);
    } catch (e) {
      setError(e.message);
      setBusy(false);
    }
  }
  return (
    <Modal close={() => !busy && close()}>
      <h2>Upload a PDF</h2>
      <form onSubmit={submit}>
        <fieldset disabled={busy}>
          <label className="picker">
            <UploadCloud />
            {file?.name || "Choose PDF"}
            <input
              type="file"
              accept=".pdf"
              onChange={(e) => {
                const f = e.target.files[0];
                if (f) {
                  setFile(f);
                  setTitle(f.name.replace(/\.pdf$/i, ""));
                }
              }}
            />
          </label>
          <label>
            Document title
            <input
              required
              maxLength="255"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
            />
          </label>
          {error && <p role="alert">{error}</p>}
          <button className="primary" disabled={!file || !title.trim()}>
            {busy ? (
              <>
                <LoaderCircle className="spin" />
                Indexing PDF…
              </>
            ) : (
              <>
                Add to garden <ArrowRight />
              </>
            )}
          </button>
        </fieldset>
      </form>
    </Modal>
  );
}
function EntityPanel({ path, ask }) {
  const [items, setItems] = useState(null),
    [filter, setFilter] = useState(""),
    [busy, setBusy] = useState(false),
    [error, setError] = useState("");
  useEffect(() => {
    let active = true;
    api(path + "/entities")
      .then((rows) => {
        if (active) setItems(rows);
      })
      .catch((e) => {
        if (active) setError(e.message);
      });
    return () => {
      active = false;
    };
  }, [path]);
  async function rebuild() {
    setBusy(true);
    setError("");
    try {
      await api(path + "/entities", { method: "POST" });
      setItems(await api(path + "/entities"));
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  const shown =
    items?.filter((e) =>
      (e.name + " " + e.type).toLowerCase().includes(filter.toLowerCase()),
    ) || [];
  return (
    <details className="entities">
      <summary>Entities {items && " · " + items.length}</summary>
      <p>
        Choose a name to start a search across this document. People, locations
        and organizations are detected automatically and may be misclassified.
      </p>
      <div className="row">
        {!!items?.length && (
          <input
            type="search"
            aria-label="Filter entities"
            placeholder="Filter by name or type"
            value={filter}
            onChange={(e) => setFilter(e.target.value)}
          />
        )}
        <button onClick={rebuild} disabled={busy}>
          <RefreshCw className={busy ? "spin" : ""} />
          {busy
            ? "Indexing…"
            : items?.length
              ? "Rebuild entity index"
              : "Extract entities"}
        </button>
      </div>
      {error && <p role="alert">{error}</p>}
      <div className="entityList">
        {shown.map((e) => (
          <button key={e.id} onClick={() => ask(e.name)}>
            <span>
              {e.name}
              <small>{e.type}</small>
            </span>
            <small>
              {e.passages} {e.passages === 1 ? "passage" : "passages"} ·{" "}
              {e.sections} {e.sections === 1 ? "section" : "sections"}
            </small>
          </button>
        ))}
      </div>
      {items && shown.length === 0 && !busy && (
        <p>{filter ? "No matches." : "No indexed entities."}</p>
      )}
    </details>
  );
}
function Inspector({ doc, back, ask, removed, highlight }) {
  const [data, set] = useState(null),
    [confirm, show] = useState(false),
    [error, fail] = useState(""),
    [busy, lock] = useState(false);
  const path = "documents/" + doc.id;
  useEffect(() => {
    let active = true;
    const load = () =>
      Promise.all([api(path + "/hierarchy"), api(path + "/ingestion-runs")])
        .then(([nodes, runs]) => {
          if (active) set({ nodes, runs });
        })
        .catch((e) => active && fail(e.message));
    load();
    const timer = setInterval(() => {
      if (active && doc.status === "germinating") load();
    }, 4000);
    return () => {
      active = false;
      clearInterval(timer);
    };
  }, [path, doc.status]);
  useEffect(() => {
    if (data && highlight)
      document.getElementById(highlight)?.scrollIntoView({ block: "center" });
  }, [data, highlight]);
  async function remove() {
    lock(true);
    try {
      await api(path, { method: "DELETE" });
      removed();
    } catch (e) {
      fail(e.message);
      show(false);
      lock(false);
    }
  }
  const branches = data?.nodes.filter((n) => n.nodeType === "branch") || [];
  const leaves = data?.nodes.filter((n) => n.nodeType === "leaf") || [];
  return (
    <>
      <button className="back" onClick={back}>
        <ArrowLeft /> Back
      </button>
      <section className="paper">
        <div className="row">
          <span className="eyebrow">Plant inspector</span>
          <button
            className="icon danger"
            aria-label="Delete document"
            onClick={() => show(true)}
          >
            <Trash2 />
          </button>
        </div>
        <h1>{doc.title}</h1>
        <p>
          {doc.filename} · {date(doc.uploadedAt)}
        </p>
        {error && <p role="alert">{error}</p>}
        {data && (
          <>
            <div className="row">
              <p>
                {branches.length} sections · {leaves.length} chunks
              </p>
              <button
                className="primary"
                disabled={doc.status !== "grown"}
                onClick={() => ask()}
              >
                <MessagesSquare /> Ask this document
              </button>
            </div>
            {doc.status === "grown" && <EntityPanel path={path} ask={ask} />}
            <h3>Document structure</h3>
            {branches.map((b) => {
              const chunks = leaves
                .filter((l) => l.parentId === b.id)
                .sort((a, b) => a.chunkIndex - b.chunkIndex);
              return (
                <details
                  key={b.id}
                  open={chunks.some((n) => n.id === highlight)}
                >
                  <summary>
                    {b.title} · {chunks.length} chunks
                  </summary>
                  {chunks.map((l) => (
                    <article
                      key={l.id}
                      id={l.id}
                      className={highlight === l.id ? "highlight" : ""}
                    >
                      <small>{l.title}</small>
                      <p>{l.content}</p>
                    </article>
                  ))}
                </details>
              );
            })}
            <h3>Ingestion history</h3>
            {!data.runs.length && <p>No runs recorded.</p>}
            {data.runs.map((r) => (
              <p key={r.id}>
                {r.status} · {r.embeddingModel} ·{" "}
                {new Date(r.startedAt).toLocaleString()}
                {r.status === "failed" &&
                  " · Check that the PDF has readable text and upload it again."}
              </p>
            ))}
          </>
        )}
      </section>
      {confirm && (
        <Modal close={() => !busy && show(false)}>
          <h2>Delete document?</h2>
          <p>
            “{doc.title}” and its indexed passages will be permanently removed.
          </p>
          <div className="row">
            <button disabled={busy} onClick={() => show(false)}>
              Cancel
            </button>
            <button className="primary red" disabled={busy} onClick={remove}>
              Delete permanently
            </button>
          </div>
        </Modal>
      )}
    </>
  );
}
function App() {
  const [docs, setDocs] = useState([]),
    [page, go] = useState("garden"),
    [upload, setUpload] = useState(null),
    [loading, load] = useState(true),
    [error, fail] = useState(""),
    [filter, filterBy] = useState(""),
    [sort, sortBy] = useState("Newest first"),
    [scope, limit] = useState(""),
    [query, type] = useState(""),
    [hits, results] = useState(null),
    [mode, setMode] = useState("hybrid"),
    [budget, changeBudget] = useState(2000),
    [busy, wait] = useState(false),
    [msg, message] = useState(""),
    [drag, hover] = useState(false);
  async function refresh() {
    try {
      const d = await api("documents");
      setDocs(d);
      fail("");
    } catch (e) {
      fail(e.message);
    } finally {
      load(false);
    }
  }
  useEffect(() => {
    refresh();
  }, []);
  useEffect(() => {
    if (docs.some((d) => d.status === "germinating")) {
      const t = setInterval(refresh, 5000);
      return () => clearInterval(t);
    }
  }, [docs]);
  const ready = docs.filter((d) => d.status === "grown");
  const visible = docs
    .filter((d) =>
      (d.title + " " + (d.filename || ""))
        .toLowerCase()
        .includes(filter.toLowerCase()),
    )
    .sort((a, b) =>
      sort === "Title A–Z"
        ? a.title.localeCompare(b.title)
        : (new Date(b.uploadedAt) - new Date(a.uploadedAt)) *
          (sort === "Oldest first" ? -1 : 1),
    );
  function nav(p) {
    go(p);
    message("");
    window.scrollTo(0, 0);
  }
  function ask(id = "", name = "") {
    limit(id);
    results(null);
    type(name);
    nav("ask");
  }
  async function search(e) {
    e.preventDefault();
    wait(true);
    message("");
    results(null);
    try {
      results(
        await api("search/compare", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ query, documentId: scope || null, topK: 10 }),
        }),
      );
    } catch (e) {
      message(e.message);
    } finally {
      wait(false);
    }
  }
  const doc = docs.find((d) => d.id === page.id);
  return (
    <>
      <header>
        <div className="wrap bar">
          <button className="brand" onClick={() => nav("garden")}>
            <Sprout />
            ContextQA
          </button>
          <nav>
            <button
              className={page !== "ask" ? "active" : ""}
              onClick={() => nav("garden")}
            >
              <Leaf />
              Garden
            </button>
            <button
              className={page === "ask" ? "active" : ""}
              onClick={() => nav("ask")}
            >
              <MessagesSquare />
              Ask
            </button>
          </nav>
          <small className="local">
            <i className={error ? "offline" : ""} />
            {error ? "Offline" : loading ? "Connecting" : "Local workspace"}
          </small>
        </div>
      </header>
      <main className="wrap">
        {error && (
          <div role="alert">
            {error}{" "}
            <button onClick={refresh}>
              <RefreshCw />
              Retry
            </button>
          </div>
        )}
        {msg && <p role="status">{msg}</p>}
        {page === "garden" ? (
          <>
            <section className="hero">
              <Scene />
              <div>
                <span className="eyebrow">
                  <span />
                  Document library
                </span>
                <h1>Your garden</h1>
                <p>Upload PDFs and search their contents by meaning.</p>
                <button className="primary" onClick={() => setUpload({})}>
                  <Plus />
                  Upload PDF
                </button>
              </div>
            </section>
            <div className="tools row">
              <h2>
                Documents <b>{docs.length}</b>
              </h2>
              <div className="controls">
                <label className="search">
                  <Search />
                  <input
                    type="search"
                    placeholder="Find a document"
                    aria-label="Find a document"
                    value={filter}
                    onChange={(e) => filterBy(e.target.value)}
                  />
                </label>
                <select
                  aria-label="Sort documents"
                  value={sort}
                  onChange={(e) => sortBy(e.target.value)}
                >
                  {["Newest first", "Oldest first", "Title A–Z"].map((o) => (
                    <option key={o}>{o}</option>
                  ))}
                </select>
              </div>
            </div>
            {loading ? (
              <p>Loading documents…</p>
            ) : visible.length ? (
              <div className="grid">
                {visible.map((d) => (
                  <button
                    key={d.id}
                    className="card"
                    onClick={() => nav({ id: d.id, from: "garden" })}
                  >
                    <div className="row">
                      <FileText />
                      <small>{status[d.status] || d.status}</small>
                    </div>
                    <h3>{d.title}</h3>
                    <div className="row">
                      <small>{date(d.uploadedAt)}</small>
                      <ArrowUpRight />
                    </div>
                  </button>
                ))}
              </div>
            ) : filter ? (
              <button onClick={() => filterBy("")}>
                No matches · Clear search
              </button>
            ) : (
              !error && (
                <button
                  className={"empty " + (drag ? "drag" : "")}
                  onDragOver={(e) => {
                    e.preventDefault();
                    hover(true);
                  }}
                  onDragLeave={() => hover(false)}
                  onDrop={(e) => {
                    e.preventDefault();
                    hover(false);
                    setUpload({ file: e.dataTransfer.files[0] });
                  }}
                  onClick={() => setUpload({})}
                >
                  <span className="round">
                    <Sprout />
                  </span>
                  <h2>Plant your first document</h2>
                  <span>
                    Drag a PDF here or <u>browse files</u>
                  </span>
                  <small>PDF only · Up to 50 MB</small>
                </button>
              )
            )}
          </>
        ) : page === "ask" ? (
          <section className="paper ask">
            <span className="eyebrow">
              <BookOpen />
              Semantic search
            </span>
            <h1>Ask your garden</h1>
            <p>Find matching passages and open their sources.</p>
            <form onSubmit={search}>
              <select
                aria-label="Search scope"
                disabled={busy}
                value={scope}
                onChange={(e) => {
                  limit(e.target.value);
                  results(null);
                }}
              >
                <option value="">All ready documents</option>
                {ready.map((d) => (
                  <option value={d.id} key={d.id}>
                    {d.title}
                  </option>
                ))}
              </select>
              <div className="question">
                <input
                  required
                  aria-label="Question"
                  placeholder="What would you like to know?"
                  disabled={busy}
                  value={query}
                  onChange={(e) => {
                    type(e.target.value);
                    results(null);
                  }}
                />
                <button
                  className="primary"
                  disabled={busy || !query.trim() || !ready.length}
                >
                  {busy ? <LoaderCircle className="spin" /> : <Search />}Search
                </button>
              </div>
            </form>
            {!ready.length && (
              <button onClick={() => setUpload({})}>
                <Plus />
                Upload a PDF to start searching
              </button>
            )}
            {hits &&
              (hits.candidateCount ? (
                <>
                  <div className="rankBar">
                    <div
                      className="switch"
                      role="group"
                      aria-label="Search view"
                    >
                      {["vector", "hybrid", "context"].map((m) => (
                        <button
                          key={m}
                          aria-pressed={mode === m}
                          onClick={() => setMode(m)}
                        >
                          {m[0].toUpperCase() + m.slice(1)}
                        </button>
                      ))}
                    </div>
                    {mode !== "context" && (
                      <small>
                        Showing {hits[mode].length} of{" "}
                        {mode === "vector"
                          ? hits.vectorCount
                          : hits.candidateCount}{" "}
                        candidates
                      </small>
                    )}
                  </div>
                  {mode === "context" ? (
                    <ContextPreview
                      query={query}
                      api={api}
                      documentId={scope}
                      budget={budget}
                      changeBudget={changeBudget}
                      openSource={(id, highlight) =>
                        nav({ id, highlight, from: "ask" })
                      }
                    />
                  ) : (
                    <p className="hint">
                      {mode === "vector"
                        ? "Ordered by similarity to your question."
                        : "Balances meaning, keyword matches and document structure. Repeated passages appear later."}
                    </p>
                  )}
                </>
              ) : (
                <h3>No matching passages</h3>
              ))}
            {hits?.[mode]?.map(
              (
                {
                  passage: h,
                  vectorRank,
                  graphRank,
                  graphScore,
                  keywordRank,
                  keywordScore,
                  deferred,
                  rrf,
                  signals,
                },
                index,
              ) => (
                <article key={h.nodeId}>
                  <div className="rankLine">
                    <b>#{index + 1}</b>
                    {mode === "hybrid" && (
                      <small className={vectorRank > index + 1 ? "up" : ""}>
                        {vectorRank > hits.vectorCount
                          ? "Additional candidate"
                          : vectorRank === index + 1
                            ? "Unchanged"
                            : (vectorRank > index + 1 ? "↑ " : "↓ ") +
                              Math.abs(vectorRank - index - 1) +
                              " from #" +
                              vectorRank}
                      </small>
                    )}
                    <small>Cosine {h.similarity.toFixed(3)}</small>
                    {mode === "hybrid" && (
                      <small>Weighted RRF {rrf.toFixed(5)}</small>
                    )}
                  </div>
                  <strong>
                    {h.documentTitle}
                    {h.section && " · " + h.section}
                    {h.chunkIndex != null && " · Chunk " + (h.chunkIndex + 1)}
                  </strong>
                  {mode === "hybrid" && signals.entities?.length > 0 && (
                    <div className="entityTags">
                      {signals.entities.map((name) => (
                        <span key={name}>{name}</span>
                      ))}
                    </div>
                  )}
                  {mode === "hybrid" && (
                    <details className="evidence">
                      <summary>Why this rank?</summary>
                      <p>
                        {vectorRank > hits.vectorCount
                          ? "Outside vector shortlist · Fusion position #"
                          : "Vector rank #"}
                        {vectorRank} · Graph rank #{graphRank} · Graph score{" "}
                        {graphScore.toFixed(3)}
                      </p>
                      {signals.entities?.length > 0 && (
                        <p>
                          Matched names in this passage contribute to the graph
                          score: {signals.entities.join(", ")}.
                        </p>
                      )}
                      <p>
                        Other candidates in this document:{" "}
                        {signals.documentPeers}. In this section:{" "}
                        {signals.sectionPeers}. Adjacent chunks:{" "}
                        {signals.neighbours}. Strongest direct link:{" "}
                        {signals.edgeWeight.toFixed(2)}.
                      </p>
                      <small>
                        {hits.keywordWeight > 0
                          ? `Keyword rank #${keywordRank} · Keyword score ${keywordScore.toFixed(2)}. Ranking weights: 45% meaning, 50% keywords, 5% graph.`
                          : "No distinguishing keyword matches. Ranking weights: 95% meaning, 5% graph."}{" "}
                        Each weight is divided by 60 plus its rank, then the
                        scores are added.
                        {deferred &&
                          " This passage received a small penalty for overlapping an earlier result."}
                      </small>
                    </details>
                  )}
                  <p>{h.content}</p>
                  <button
                    onClick={() =>
                      nav({
                        id: h.documentId,
                        highlight: h.nodeId,
                        from: "ask",
                      })
                    }
                  >
                    Open source <ChevronRight />
                  </button>
                </article>
              ),
            )}
          </section>
        ) : doc ? (
          <Inspector
            doc={doc}
            back={() => nav(page.from)}
            highlight={page.highlight}
            ask={(name) => ask(doc.id, name)}
            removed={() => {
              results(null);
              limit("");
              nav("garden");
              refresh();
            }}
          />
        ) : (
          <button onClick={() => nav("garden")}>Return to garden</button>
        )}
      </main>
      {upload && (
        <Upload
          initial={upload.file}
          close={() => setUpload(null)}
          done={(r) => {
            setUpload(null);
            filterBy("");
            results(null);
            nav("garden");
            refresh();
            message(
              r.status === "completed"
                ? "Document indexed and ready to search."
                : "Indexing failed. Open the document for details.",
            );
          }}
        />
      )}
    </>
  );
}
createRoot(document.getElementById("root")).render(<App />);
