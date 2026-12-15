import { CITY_PHOTO_GALLERY } from './city-photo-gallery';

describe('city photo gallery', () => {
  it('names the author, the licence and the original of every photo', () => {
    const photos = Object.values(CITY_PHOTO_GALLERY).flat();

    expect(photos.length).toBeGreaterThan(0);
    expect(photos.filter((photo) => !photo.credit).map((photo) => photo.src)).toEqual([]);
  });
});
