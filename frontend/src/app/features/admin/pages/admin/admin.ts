import { HttpClient } from '@angular/common/http';
import { Component, inject, OnDestroy, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { PageResponse } from '@/shared/models/page-response';

interface CatalogOption { id: string; name: string; imageUrl: string | null; }
type CatalogType = 'cities' | 'hotels' | 'restaurants' | 'places';

@Component({ selector: 'app-admin', imports: [FormsModule], templateUrl: './admin.html', styleUrl: './admin.scss' })
export class Admin implements OnInit, OnDestroy {
    private readonly http = inject(HttpClient);
    category: CatalogType = 'cities';
    selectedId = '';
    page = 0;
    pages = 0;
    entries = signal<CatalogOption[]>([]);
    preview = signal<string | null>(null);
    error = signal<string | null>(null);
    success = signal<string | null>(null);
    busy = signal(false);
    private file: File | null = null;

    ngOnInit(): void { this.load(); }
    ngOnDestroy(): void { this.clearPreview(); }
    load(page = 0): void {
        this.page = page; this.selectedId = ''; this.error.set(null);
        this.http.get<PageResponse<CatalogOption>>(`/api/v1/${this.category}`, { params: { page, size: 50 } }).subscribe({
            next: result => { this.entries.set(result.content); this.pages = result.totalPages; },
            error: () => this.error.set('Could not load catalog entries.')
        });
    }
    selectFile(event: Event): void {
        const input = event.target as HTMLInputElement;
        const file = input.files?.[0];
        this.clearPreview(); this.error.set(null); this.success.set(null);
        if (!file) return;
        if (!['image/jpeg', 'image/png'].includes(file.type) || file.size > 5 * 1024 * 1024) {
            this.error.set('Choose a JPEG or PNG image of at most 5 MiB.'); input.value = ''; return;
        }
        this.file = file; this.preview.set(URL.createObjectURL(file));
    }
    upload(): void {
        if (!this.file || !this.selectedId || this.busy()) return;
        const body = new FormData(); body.append('file', this.file);
        this.busy.set(true); this.error.set(null); this.success.set(null);
        this.http.post<{ imageUrl: string }>(`/api/v1/admin/media/${this.category}/${this.selectedId}`, body).subscribe({
            next: result => {
                this.entries.update(entries => entries.map(entry => entry.id === this.selectedId ? { ...entry, imageUrl: result.imageUrl } : entry));
                this.busy.set(false); this.clearPreview(); this.success.set('Catalog image updated.');
            },
            error: () => { this.busy.set(false); this.error.set('Image upload failed. Check the file and try again.'); }
        });
    }
    remove(): void {
        if (!this.selectedId || this.busy() || !window.confirm('Remove this catalog image?')) return;
        this.busy.set(true); this.error.set(null); this.success.set(null);
        this.http.delete(`/api/v1/admin/media/${this.category}/${this.selectedId}`).subscribe({
            next: () => {
                this.entries.update(entries => entries.map(entry => entry.id === this.selectedId ? { ...entry, imageUrl: null } : entry));
                this.busy.set(false); this.clearPreview(); this.success.set('Catalog image removed.');
            },
            error: () => { this.busy.set(false); this.error.set('Could not remove the catalog image.'); }
        });
    }
    currentImage(): string | null { return this.entries().find(entry => entry.id === this.selectedId)?.imageUrl ?? null; }
    private clearPreview(): void {
        const url = this.preview(); if (url) URL.revokeObjectURL(url);
        this.preview.set(null); this.file = null;
    }
}
