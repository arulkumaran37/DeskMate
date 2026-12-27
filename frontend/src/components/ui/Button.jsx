import { forwardRef } from 'react';

const VARIANT_STYLES = {
  primary:
    'bg-accent text-white border border-accent hover:bg-accent-hover hover:border-accent-hover disabled:opacity-50',
  secondary:
    'bg-surface text-ink border border-border-strong hover:bg-surface-subtle disabled:opacity-50',
  danger:
    'bg-danger text-white border border-danger hover:bg-danger-hover hover:border-danger-hover disabled:opacity-50',
  ghost:
    'bg-transparent text-ink-secondary border border-transparent hover:bg-surface-subtle hover:text-ink disabled:opacity-50',
};

const SIZE_STYLES = {
  sm: 'h-8 px-2.5 text-[13px] gap-1.5',
  md: 'h-9 px-3.5 text-[13px] gap-2',
};

export const Button = forwardRef(function Button(
  { variant = 'secondary', size = 'md', type = 'button', className = '', children, ...props },
  ref,
) {
  return (
    <button
      ref={ref}
      type={type}
      className={`inline-flex items-center justify-center rounded-[5px] font-medium whitespace-nowrap transition-colors ${VARIANT_STYLES[variant]} ${SIZE_STYLES[size]} ${className}`}
      {...props}
    >
      {children}
    </button>
  );
});
