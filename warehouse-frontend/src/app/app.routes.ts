import { Routes } from '@angular/router';

import { LoginComponent } from './pages/login/login.component';
import { ForgotPasswordComponent } from './pages/forgot-password/forgot-password.component';

import { ClientOrdersComponent } from './pages/client/orders.component';

import { ManagerOrdersComponent } from './pages/manager/orders.component';
import { ManagerItemsComponent } from './pages/manager/items.component';
import { ManagerTrucksComponent } from './pages/manager/trucks.component';

import { AdminUsersComponent } from './pages/admin/users.component';
import { AdminSettingsComponent } from './pages/admin/settings.component';

import { roleGuard } from './core/auth.guard';
import { ProfileComponent } from './pages/profile/profile.component';

export const routes: Routes = [

  // Default
  {
    path: '',
    redirectTo: 'login',
    pathMatch: 'full'
  },

  // Authentication
  {
    path: 'login',
    component: LoginComponent
  },

  // Deliberately unguarded: whoever needs a password reset is by definition logged out.
  {
    path: 'forgot-password',
    component: ForgotPasswordComponent
  },
    // Profile - available to authenticated users
  {
    path: 'profile',
    component: ProfileComponent
  },
  // CLIENT
  {
    path: 'client/orders',
    component: ClientOrdersComponent,
    canActivate: [roleGuard(['CLIENT'])]
  },

  // WAREHOUSE MANAGER
  {
    path: 'manager/orders',
    component: ManagerOrdersComponent,
    canActivate: [roleGuard(['WAREHOUSE_MANAGER'])]
  },

  {
    path: 'manager/items',
    component: ManagerItemsComponent,
    canActivate: [roleGuard(['WAREHOUSE_MANAGER'])]
  },

  {
    path: 'manager/trucks',
    component: ManagerTrucksComponent,
    canActivate: [roleGuard(['WAREHOUSE_MANAGER'])]
  },

  // SYSTEM ADMIN
  {
    path: 'admin/users',
    component: AdminUsersComponent,
    canActivate: [roleGuard(['SYSTEM_ADMIN'])]
  },

  {
    path: 'admin/settings',
    component: AdminSettingsComponent,
    canActivate: [roleGuard(['SYSTEM_ADMIN'])]
  },

  // Must ALWAYS be last
  {
    path: '**',
    redirectTo: 'login'
  }

];