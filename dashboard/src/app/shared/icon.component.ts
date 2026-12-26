import { Component, input } from '@angular/core';

@Component({
  selector: 'jt-icon',
  standalone: true,
  template: `
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7"
      stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
      @switch (name()) {
        @case ('brand') {
          <path d="M4 8h16v11H4zM8 8V5h8v3M4 12h16M10 12v2h4v-2" />
        }
        @case ('file') {
          <path d="M6 3h8l4 4v14H6zM14 3v5h4M9 12h6M9 16h6" />
        }
        @case ('briefcase') {
          <path d="M3 8h18v12H3zM8 8V5h8v3M3 13h18M10 13v2h4v-2" />
        }
        @case ('chart') {
          <path d="M4 20h16M7 16v-4M12 16V8M17 16V4" />
        }
        @case ('mail') {
          <rect x="3" y="5" width="18" height="14" rx="2" /><path d="m4 7 8 6 8-6" />
        }
        @case ('calendar') {
          <rect x="3" y="5" width="18" height="16" rx="2" /><path d="M7 3v4M17 3v4M3 10h18M8 14h3M14 14h2" />
        }
        @case ('check') { <path d="m5 12 4 4L19 6" /> }
        @case ('layers') { <path d="m3 8 9-5 9 5-9 5zM3 12l9 5 9-5M3 16l9 5 9-5" /> }
        @case ('eye') {
          <path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12z" /><circle cx="12" cy="12" r="3" />
        }
        @case ('eye-off') {
          <path d="M3 3l18 18M10 5.2A12 12 0 0 1 12 5c6.5 0 10 7 10 7a17 17 0 0 1-3 3.8M6.2 6.4A19 19 0 0 0 2 12s3.5 7 10 7c1.4 0 2.7-.3 3.9-.8M10 10a3 3 0 0 0 4 4" />
        }
        @case ('lock') { <rect x="6" y="10" width="12" height="11" rx="2" /><path d="M8 10V7a4 4 0 0 1 8 0v3" /> }
        @case ('arrow') { <path d="M5 12h14m-6-6 6 6-6 6" /> }
        @case ('panel') { <rect x="3" y="4" width="18" height="16" rx="2" /><path d="M9 4v16" /> }
        @case ('back') { <path d="m15 5-7 7 7 7" /> }
        @case ('grid') { <rect x="3" y="3" width="7" height="7" rx="1" /><rect x="14" y="3" width="7" height="7" rx="1" /><rect x="3" y="14" width="7" height="7" rx="1" /><rect x="14" y="14" width="7" height="7" rx="1" /> }
        @case ('search') { <circle cx="10.5" cy="10.5" r="6.5" /><path d="m16 16 5 5" /> }
        @case ('users') { <circle cx="9" cy="8" r="3" /><path d="M3 19v-2a6 6 0 0 1 12 0v2M16 5a3 3 0 0 1 0 6m2 3a5 5 0 0 1 3 5" /> }
        @case ('activity') { <rect x="3" y="4" width="18" height="16" rx="3" /><path d="M5 13h4l2-5 3 9 2-4h3" /> }
        @case ('clock') { <circle cx="12" cy="12" r="9" /><path d="M12 7v5l3 2" /> }
        @case ('settings') { <circle cx="12" cy="12" r="4" /><path d="m9 3 1 2h4l1-2 3 2-1 2 2 3 2 1v3l-2 1-2 3 1 2-3 2-1-2h-4l-1 2-3-2 1-2-2-3-2-1v-3l2-1 2-3-1-2z" /> }
        @case ('logout') { <path d="M10 4H5v16h5m4-12 4 4-4 4m-6-4h10" /> }
        @case ('chevron') { <path d="m8 10 4 4 4-4" /> }
        @case ('plus') { <path d="M12 5v14M5 12h14" /> }
        @case ('menu') { <path d="M4 7h16M4 12h16M4 17h16" /> }
        @case ('building') { <path d="M4 21V5h11v16M15 10h5v11M2 21h20M7 8h2m2 0h1M7 12h2m2 0h1M7 16h2m7-2h2" /> }
        @case ('link') { <path d="m10 13 4-4m-6 7-1 1a4 4 0 0 1-6-6l4-4a4 4 0 0 1 6 0m2 1 1-1a4 4 0 0 1 6 6l-4 4a4 4 0 0 1-6 0" transform="translate(2 0)" /> }
        @case ('dollar') { <path d="M12 2v20m5-15c-1-2-3-3-5-3-3 0-5 2-5 5 0 5 10 2 10 7 0 3-2 4-5 4-2 0-5-1-6-3" /> }
      }
    </svg>
  `,
  styles: [':host { display: inline-flex; width: 1em; height: 1em; flex-shrink: 0; } svg { width: 100%; height: 100%; }']
})
export class IconComponent {
  readonly name = input.required<string>();
}
