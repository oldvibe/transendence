import { googleMapsUrl } from './google-maps-url';

describe('googleMapsUrl', () => {
  it('puts latitude before longitude', () => {
    expect(googleMapsUrl(34.0027, -4.9701)).toBe(
      'https://www.google.com/maps/search/?api=1&query=34.0027%2C-4.9701',
    );
  });

  it('gives no link when a coordinate is missing', () => {
    expect(googleMapsUrl(null, -4.97)).toBeNull();
    expect(googleMapsUrl(34, undefined)).toBeNull();
  });
});
