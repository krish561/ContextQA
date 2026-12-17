import React, { useState, useEffect } from "react";
import { Copy, BookOpen } from "lucide-react";

export default function ContextPreview({
  query,
  documentId,
  budget,
  changeBudget,
  openSource,
  api,
}) {
  const [context, setContext] = useState(null);
  const [error, setError] = useState("");
  const [copyStatus, setCopyStatus] = useState("");
  useEffect(() => {
    const abort = new AbortController();
    setContext(null);
    setError("");
    setCopyStatus("");
    api("search/context", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ query, documentId: documentId || null, budget }),
      signal: abort.signal,
    })
      .then((data) => {
        if (!abort.signal.aborted) setContext(data);
      })
      .catch((e) => {
        if (!abort.signal.aborted) setError(e.message);
      });
    return () => abort.abort();
  }, [query, documentId, budget, api]);
  async function copy() {
    try {
      await navigator.clipboard.writeText(context.text);
      setCopyStatus("Copied");
    } catch {
      setCopyStatus("Clipboard unavailable. Select the text below.");
    }
  }
  return (
    <section className="context">
      <p className="hint">
        Source excerpts from Hybrid search, grouped in reading order. Adjacent
        passages share one citation.
      </p>
      <div className="row">
        <label>
          Token budget{" "}
          <select
            value={budget}
            onChange={(e) => changeBudget(Number(e.target.value))}
          >
            {[500, 1000, 2000, 4000, 8000].map((n) => (
              <option key={n} value={n}>
                {n.toLocaleString("en")}
              </option>
            ))}
          </select>
        </label>
        {context?.text && (
          <button onClick={copy}>
            <Copy />
            Copy context
          </button>
        )}
      </div>
      {copyStatus && <small role="status">{copyStatus}</small>}
      {error ? (
        <p role="alert">{error}</p>
      ) : !context ? (
        <p aria-live="polite">Assembling context…</p>
      ) : (
        <>
          <progress
            aria-label="Context tokens"
            value={context.tokens}
            max={context.budget}
          />
          <div className="row">
            <small>
              {context.tokens.toLocaleString("en")} /{" "}
              {context.budget.toLocaleString("en")} tokens · {context.tokenizer}
            </small>
            <small>
              {context.selectedHits} of {context.totalHits} ranked passages ·{" "}
              {context.sources.length} citations
            </small>
          </div>
          {context.budgetLimited && (
            <p className="hint">
              Some passages exceeded the remaining budget. Increase it to
              include more text.
            </p>
          )}
          {!context.text && <p>No source text fits this selection.</p>}
          {context.sources.map((s) => (
            <article key={s.citation}>
              <strong>
                [{s.citation}] {s.title}
                {s.section && " — " + s.section}
              </strong>
              <p>{s.content}</p>
              <div className="sourceLinks">
                {s.chunks.map((ref) => (
                  <button
                    key={ref.nodeId}
                    onClick={() => openSource(s.documentId, ref.nodeId)}
                  >
                    <BookOpen />
                    {ref.chunkIndex == null
                      ? "Source"
                      : "Chunk " + (ref.chunkIndex + 1)}{" "}
                    · {ref.retrievalRank ? "#" + ref.retrievalRank : "Nearby"}
                  </button>
                ))}
              </div>
            </article>
          ))}
        </>
      )}
    </section>
  );
}
