import { Component, DestroyRef, inject } from '@angular/core';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { IconComponent } from '../../shared/icon.component';

@Component({
  selector: 'jt-preview',
  standalone: true,
  imports: [IconComponent],
  templateUrl: './preview.component.html'
})
export class PreviewComponent {
  readonly views = ['Resumes', 'Applications', 'Updates', 'Interviews', 'Documents', 'Insights', 'Progress', 'Versions'];
  readonly icons = ['file', 'briefcase', 'mail', 'calendar', 'layers', 'chart', 'check', 'layers'];
  readonly counts = ['2 files', '12 applied', '5 new', '3 scheduled', '6 files', '30 days', '75%', 'v3.0'];
  readonly positions = [
    { x: 66, y: 64 }, { x: 220, y: 64 }, { x: 374, y: 64 },
    { x: 374, y: 160 }, { x: 66, y: 160 }, { x: 66, y: 256 },
    { x: 220, y: 256 }, { x: 374, y: 256 }
  ];
  active = 0;
  previous = -1;
  private hovered = false;
  private focused = false;
  get paused(): boolean { return this.hovered || this.focused || this.motion.matches; }
  private timer: ReturnType<typeof setInterval> | undefined;
  private readonly motion = window.matchMedia('(prefers-reduced-motion: reduce)');
  private readonly sanitizer = inject(DomSanitizer);
  private objectUrl: string | undefined;
  pdfUrl: SafeResourceUrl | null = null;
  pdfName = '';
  fileError = '';

  constructor() {
    const onMotionChange = () => this.schedule();
    this.motion.addEventListener('change', onMotionChange);
    this.schedule();
    inject(DestroyRef).onDestroy(() => {
      clearInterval(this.timer);
      this.motion.removeEventListener('change', onMotionChange);
      if (this.objectUrl) URL.revokeObjectURL(this.objectUrl);
    });
  }

  private schedule(): void {
    clearInterval(this.timer);
    if (this.motion.matches || this.hovered || this.focused) return;
    this.timer = setInterval(() => this.select((this.active + 1) % this.views.length), 3500);
  }

  select(index: number): void {
    if (index !== this.active) {
      this.previous = this.active;
      this.active = index;
    }
    this.schedule();
  }

  setHover(value: boolean): void {
    this.hovered = value;
    this.schedule();
  }

  focusIn(): void {
    this.focused = true;
    this.schedule();
  }

  focusOut(event: FocusEvent): void {
    if (!(event.currentTarget as HTMLElement).contains(event.relatedTarget as Node | null)) {
      this.focused = false;
      this.schedule();
    }
  }

  choosePdf(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    if (!file.name.toLowerCase().endsWith('.pdf') || (file.type && file.type !== 'application/pdf')) {
      this.fileError = 'Please choose a PDF file.';
      input.value = '';
      return;
    }
    if (this.objectUrl) URL.revokeObjectURL(this.objectUrl);
    this.objectUrl = URL.createObjectURL(file);
    this.pdfUrl = this.sanitizer.bypassSecurityTrustResourceUrl(this.objectUrl + '#toolbar=0&navpanes=0');
    this.pdfName = file.name;
    this.fileError = '';
    input.value = '';
  }
}
