import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  NavigationEnd,
  Router,
  RouterLink,
  RouterLinkActive,
  RouterOutlet,
} from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { filter, map, startWith } from 'rxjs';
import {AuthService} from '../../core/auth/auth.service';

interface NavItem {
  label: string;
  route: string;
  icon: 'dashboard' | 'applications' | 'new-draft' | 'queue' | 'dealers' | 'customers' | 'audit' | 'settings' | 'search';
  exact?: boolean;
  badge?: number;
}

interface NavGroup {
  title: string;
  items: NavItem[];
}

@Component({
  selector: 'app-los-shell',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, FormsModule],
  templateUrl: './los-shell.component.html',
  styleUrl: './los-shell.component.scss',
})
export class LosShellComponent {

  private readonly router = inject(Router);
  private readonly auth = inject(AuthService);

  readonly mobileMenuOpen = signal(false);
  readonly quickSearch = signal('');

  readonly navGroups: NavGroup[] = [
    {
      title : 'APPLICATION',
      items : [
        {
          label : 'New Application',
          route : '/los/applications/new',
          icon : "new-draft",
          exact : true
        },
        {
          label : 'Get Application',
          route : '/los/applications/search',
          icon : "search",
          exact : true
        }
      ]
    },
    {
      title : 'FRAUD',
      items : [
        {
          label : 'Active cases',
          route : '/los/fraud/cases',
          icon : 'audit',
          exact : true
        },
        {
          label : 'Evaluate Manually',
          route : '/los/fraud/evaluate',
          icon : "queue",
          exact : true
        }
      ]
    },
    {
      title: 'OPERATIONS',
      items: [
        { label: 'Dashboard', route: '/los/dashboard', icon: 'dashboard', exact: true },
        { label: 'Underwriting Queue', route: '/los/workbench', icon: 'queue' },
      ],
    },
    {
      title: 'PARTNERS & RECORDS',
      items: [
        { label: 'Dealers', route: '/internal/dealers', icon: 'dealers' },
        { label: 'Customers', route: '/internal/customers', icon: 'customers' },
      ],
    },
    {
      title: 'ADMINISTRATION',
      items: [
        { label: 'Audit & Compliance', route: '/internal/audit', icon: 'audit' },
        { label: 'Settings', route: '/internal/settings', icon: 'settings' },
      ],
    },
  ];

  private readonly currentUrl = toSignal(
    this.router.events.pipe(
      filter((e): e is NavigationEnd => e instanceof NavigationEnd),
      map((e) => e.urlAfterRedirects),
      startWith(this.router.url)
    ),
    { initialValue: this.router.url }
  );

  readonly breadcrumbs = computed<string[]>(() => {
    const clean = this.currentUrl().split('?')[0].split('#')[0];
    const parts = clean.split('/').filter(Boolean);

    if (parts.length === 0) return ['LOS'];

    return parts.map((segment) => {
      if (segment === 'los') return 'LOS';
      if (segment === 'applications') return 'Applications';
      if (segment === 'new') return 'New Draft';
      if (segment === 'edit') return 'Edit Draft';
      if (segment === 'workbench') return 'Underwriting Queue';
      if (segment === 'dashboard') return 'Dashboard';
      return decodeURIComponent(segment);
    });
  });

  readonly userName = computed(() => {
    const user = this.auth.currentUser() as Record<string, any> | null;
    if (!user) return 'Team Member';
    return (
      user['fullName'] ||
      user['name'] ||
      user['email'] ||
      user['userId'] ||
      'Team Member'
    );
  });

  readonly userRole = computed(() => {
    const user = this.auth.currentUser() as Record<string, any> | null;
    const role = user?.['role'] || user?.['roles']?.[0] || 'INTERNAL';
    return String(role).toUpperCase().replaceAll('_', ' · ');
  });

  readonly userInitials = computed(() => {
    const name = this.userName().trim();
    const tokens = name.split(/\s+/).filter(Boolean);
    if (tokens.length >= 2) {
      return `${tokens[0][0]}${tokens[1][0]}`.toUpperCase();
    }
    return name.slice(0, 2).toUpperCase() || 'AL';
  });

  onQuickSearch(): void {
    const q = this.quickSearch().trim();
    if (!q) return;

    this.quickSearch.set('');
    this.mobileMenuOpen.set(false);
    this.router.navigate(['/los/applications', q]);
  }

  toggleMobileMenu(): void {
    this.mobileMenuOpen.update((v) => !v);
  }

  closeMobileMenu(): void {
    this.mobileMenuOpen.set(false);
  }

  logout(): void {
    if (typeof (this.auth as any).logout === 'function') {
      (this.auth as any).logout();
    }
    this.router.navigate(['/login']);
  }
}
