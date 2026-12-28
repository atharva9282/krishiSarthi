function StatusBadge({ grounded }) {
  const isGrounded = grounded === true;

  return (
    <span className={`status-badge ${isGrounded ? 'status-badge--grounded' : 'status-badge--not-grounded'}`}>
      {isGrounded ? 'Verified sources' : 'Not enough verified information'}
    </span>
  );
}

export default StatusBadge;