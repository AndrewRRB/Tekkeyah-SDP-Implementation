import Card from '../common/Card';

/** The undo stack as a list: undone actions are struck through, the next one to undo comes first after them. */
export default function HistoryPanel({ history }) {
  const undone = [...history.undone].reverse();

  return (
    <Card className="tk-admin-history">
      <h2 className="tk-admin-history__title">Recent actions</h2>
      {history.done.length + undone.length === 0 ? (
        <p className="tk-admin-muted">Nothing yet. Your changes will be listed here.</p>
      ) : (
        <ol className="tk-admin-history__list">
          {undone.map((text, i) => (
            <li key={`undone-${i}`} className="tk-admin-history__item tk-admin-history__item--undone">
              <s>{text}</s> <span>undone</span>
            </li>
          ))}
          {history.done.map((text, i) => (
            <li key={`done-${i}`} className="tk-admin-history__item">
              {text} {i === 0 && <span>next to undo</span>}
            </li>
          ))}
        </ol>
      )}
    </Card>
  );
}
