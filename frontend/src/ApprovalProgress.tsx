export default function ApprovalProgress({
  received,
  required,
}: {
  received: number;
  required: number;
}) {
  const percent = required === 0 ? 0 : Math.min(100, Math.round((received / required) * 100));
  return (
    <span className="progress">
      <span className="progress-track">
        <span className="progress-fill" style={{ width: `${percent}%` }} />
      </span>
      <span className="progress-value">
        {received} / {required}
      </span>
    </span>
  );
}
