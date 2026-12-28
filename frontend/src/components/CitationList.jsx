function CitationList({ citations }) {
  if (!Array.isArray(citations) || citations.length === 0) return null;

  return (
    <div className="citations">
      <h3 className="citations__title">Sources</h3>
      <ol className="citations__list">
        {citations.map((citation, index) => (
          <li
            className="citation"
            key={`${citation.documentId ?? 'document'}-${index}`}
          >
            <div className="citation__top">
              <span className="citation__title">
                {citation.documentTitle ?? 'Knowledge document'}
              </span>
              {citation.sourceName ? (
                <span className="source-badge">{citation.sourceName}</span>
              ) : null}
            </div>
            <div className="citation__meta">
              {citation.pageNumber !== undefined && citation.pageNumber !== null ? (
                <span>Page {citation.pageNumber}</span>
              ) : null}
              {citation.section ? <span>{citation.section}</span> : null}
              {citation.lastVerifiedDate ? (
                <span>Last verified: {citation.lastVerifiedDate}</span>
              ) : null}
            </div>
            {citation.sourceUrl ? (
              <a
                className="citation__link"
                href={citation.sourceUrl}
                target="_blank"
                rel="noopener noreferrer"
              >
                Open source
              </a>
            ) : null}
          </li>
        ))}
      </ol>
    </div>
  );
}

export default CitationList;