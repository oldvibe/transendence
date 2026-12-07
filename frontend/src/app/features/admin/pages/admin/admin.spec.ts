import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { vi } from 'vitest';
import { Admin } from './admin';

describe('catalog image administration', () => {
  let page: Admin;
  let http: HttpTestingController;
  beforeEach(() => {
    Object.defineProperty(URL, 'createObjectURL', { configurable: true, value: vi.fn(() => 'blob:preview') });
    Object.defineProperty(URL, 'revokeObjectURL', { configurable: true, value: vi.fn() });
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    page = TestBed.runInInjectionContext(() => new Admin());
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => { page.ngOnDestroy(); http.verify(); });
  it('uploads the selected file for the selected city and updates the preview', () => {
    page.entries.set([{ id: 'city-id', name: 'City', imageUrl: null }]);
    page.selectedId = 'city-id';
    const file = new File(['data'], 'city.png', { type: 'image/png' });
    page.selectFile({ target: { files: [file] } } as unknown as Event);
    page.upload();
    const request = http.expectOne('/api/v1/admin/media/cities/city-id');
    expect(request.request.method).toBe('POST');
    expect(request.request.body.get('file')).toBe(file);
    request.flush({ imageUrl: '/api/v1/media/uploads/image-id' });
    expect(page.currentImage()).toBe('/api/v1/media/uploads/image-id');
    expect(page.preview()).toBeNull();
  });
});
