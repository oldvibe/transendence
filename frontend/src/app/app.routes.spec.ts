import { routes } from './app.routes';
import { Catalog } from './features/catalog/catalog';
import { Restaurants } from './features/restaurants/restaurants';

describe('catalog routes', () => {
  it('opens the connected restaurant search and redirects the old link', () => {
    expect(routes.find((route) => route.path === 'explore/restaurants')?.component).toBe(Restaurants);
    expect(routes.find((route) => route.path === 'restaurants')?.redirectTo).toBe('explore/restaurants');
  });

  it('opens the requested category for each other explore route', () => {
    for (const category of ['hotels', 'places', 'transport']) {
      const route = routes.find((entry) => entry.path === `explore/${category}`);
      expect(route?.component).toBe(Catalog);
      expect(route?.data?.['category']).toBe(category);
    }
  });
});
