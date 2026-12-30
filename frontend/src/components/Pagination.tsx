interface PaginationProps {
  page: number
  totalPages: number
  totalElements: number
  onPageChange: (page: number) => void
}

export function Pagination({ page, totalPages, totalElements, onPageChange }: PaginationProps) {
  if (totalElements === 0) {
    return null
  }

  return (
    <nav className="pagination" aria-label="Pagination">
      <span>
        Page {page + 1} of {Math.max(totalPages, 1)} · {totalElements} record{totalElements === 1 ? '' : 's'}
      </span>
      <div>
        <button
          type="button"
          className="button button-outline button-small"
          disabled={page <= 0}
          onClick={() => onPageChange(page - 1)}
        >
          Previous
        </button>
        <button
          type="button"
          className="button button-outline button-small"
          disabled={page + 1 >= totalPages}
          onClick={() => onPageChange(page + 1)}
        >
          Next
        </button>
      </div>
    </nav>
  )
}
