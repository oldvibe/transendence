import { routes } from './app.routes';
import { Account } from './features/account/account';
import { Catalog } from './features/catalog/catalog';
import { Restaurants } from './features/restaurants/restaurants';

describe('catalog routes', () => {
  it('opens the connected restaurant search and redirects the old link', async () => {
    const route = routes.find((entry) => entry.path === 'explore/restaurants');
    expect(await route?.loadComponent?.()).toBe(Restaurants);
    expect(routes.find((entry) => entry.path === 'restaurants')?.redirectTo).toBe(
      'explore/restaurants',
    );
  });

  it('redirects the account root and exposes each profile section as its own route', async () => {
    expect(routes.find((route) => route.path === 'account')?.redirectTo).toBe('account/profile');

    for (const [section, path] of [
      ['profile', 'account/profile'],
      ['photo', 'account/photo'],
      ['preferences', 'account/preferences'],
      ['security', 'account/security'],
      ['delete', 'account/delete'],
    ]) {
      const route = routes.find((entry) => entry.path === path);
      expect(await route?.loadComponent?.()).toBe(Account);
      expect(route?.data?.['section']).toBe(section);
      expect(route?.canDeactivate).toHaveLength(1);
    }
  });

  it('opens the requested category for each other explore route', async () => {
    for (const category of ['hotels', 'places', 'transport']) {
      const route = routes.find((entry) => entry.path === `explore/${category}`);
      expect(await route?.loadComponent?.()).toBe(Catalog);
      expect(route?.data?.['category']).toBe(category);
    }
  });
});
