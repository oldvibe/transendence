import { LanguageCode } from '@/core/services/language.service';

export type AdminErrorKey =
  | 'loadFailed'
  | 'updateStatusFailed'
  | 'deleteFailed'
  | 'unauthorized'
  | 'forbidden';

export interface AdminTranslations {
  eyebrow: string;
  usersCount: (count: number) => string;
  subtitle: string;
  refresh: string;
  retry: string;
  searchLabel: string;
  searchPlaceholder: string;
  searchButton: string;
  clearButton: string;
  loadingUsers: string;
  emptySearch: (query: string) => string;
  emptyDefault: string;
  table: {
    user: string;
    email: string;
    roles: string;
    status: string;
    actions: string;
  };
  youBadge: string;
  status: {
    active: string;
    disabled: string;
  };
  actions: {
    viewUser: string;
    viewProfile: string;
    updating: string;
    disable: string;
    enable: string;
    deleting: string;
    deleteUser: string;
  };
  pagination: {
    ariaLabel: string;
    pageOf: (page: number, total: number) => string;
    previous: string;
    next: string;
  };
  panel: {
    userProfile: string;
    userDetails: string;
    close: string;
    noDisplayName: string;
    id: string;
    displayName: string;
    email: string;
    roles: string;
    status: string;
    twoFactorEnabled: string;
    anonymous: string;
    yes: string;
    no: string;
  };
  notifications: {
    accountEnabled: (label: string) => string;
    accountDisabled: (label: string) => string;
    userDeleted: (label: string) => string;
  };
  confirmDelete: {
    prompt: (label: string) => string;
    confirm: string;
    cancel: string;
  };
  errors: Record<AdminErrorKey, string>;
}

export const ADMIN_TRANSLATIONS: Record<LanguageCode, AdminTranslations> = {
  en: {
    eyebrow: 'Administration',
    usersCount: (count) => (count === 1 ? '1 user' : `${count} users`),
    subtitle: 'Search users, inspect accounts, enable or disable access, and remove users.',
    refresh: 'Refresh',
    retry: 'Retry',
    searchLabel: 'Search users',
    searchPlaceholder: 'Search by name or email...',
    searchButton: 'Search',
    clearButton: 'Clear',
    loadingUsers: 'Loading users...',
    emptySearch: (query) => `No users match "${query}".`,
    emptyDefault: 'No users found.',
    table: {
      user: 'User',
      email: 'Email',
      roles: 'Roles',
      status: 'Status',
      actions: 'Actions',
    },
    youBadge: 'You',
    status: {
      active: 'Active',
      disabled: 'Disabled',
    },
    actions: {
      viewUser: 'View user',
      viewProfile: 'View profile',
      updating: 'Updating...',
      disable: 'Disable',
      enable: 'Enable',
      deleting: 'Deleting...',
      deleteUser: 'Delete user',
    },
    pagination: {
      ariaLabel: 'Users pagination',
      pageOf: (page, total) => `Page ${page} of ${total}`,
      previous: 'Previous',
      next: 'Next',
    },
    panel: {
      userProfile: 'User Profile',
      userDetails: 'User Details',
      close: 'Close',
      noDisplayName: 'No display name',
      id: 'ID',
      displayName: 'Display Name',
      email: 'Email',
      roles: 'Roles',
      status: 'Status',
      twoFactorEnabled: '2FA Enabled',
      anonymous: 'Anonymous',
      yes: 'Yes',
      no: 'No',
    },
    notifications: {
      accountEnabled: (label) => `Enabled account "${label}".`,
      accountDisabled: (label) => `Disabled account "${label}".`,
      userDeleted: (label) => `Deleted user "${label}".`,
    },
    confirmDelete: {
      prompt: (label) => `Delete user "${label}" from the database? This cannot be undone.`,
      confirm: 'Delete user',
      cancel: 'Cancel',
    },
    errors: {
      loadFailed: 'Failed to load users. Please try again.',
      updateStatusFailed: 'Failed to update user status.',
      deleteFailed: 'Failed to delete user.',
      unauthorized: 'Session expired or not logged in (401). Please sign in again.',
      forbidden: 'Not allowed (403): admin role or valid CSRF token is required.',
    },
  },
  fr: {
    eyebrow: 'Administration',
    usersCount: (count) => (count <= 1 ? `${count} utilisateur` : `${count} utilisateurs`),
    subtitle: 'Recherchez des utilisateurs, consultez les comptes, activez ou désactivez l’accès et supprimez des utilisateurs.',
    refresh: 'Actualiser',
    retry: 'Réessayer',
    searchLabel: 'Rechercher des utilisateurs',
    searchPlaceholder: 'Rechercher par nom ou e-mail...',
    searchButton: 'Rechercher',
    clearButton: 'Effacer',
    loadingUsers: 'Chargement des utilisateurs...',
    emptySearch: (query) => `Aucun utilisateur ne correspond à « ${query} ».`,
    emptyDefault: 'Aucun utilisateur trouvé.',
    table: {
      user: 'Utilisateur',
      email: 'E-mail',
      roles: 'Rôles',
      status: 'Statut',
      actions: 'Actions',
    },
    youBadge: 'Vous',
    status: {
      active: 'Actif',
      disabled: 'Désactivé',
    },
    actions: {
      viewUser: 'Voir l’utilisateur',
      viewProfile: 'Voir le profil',
      updating: 'Mise à jour...',
      disable: 'Désactiver',
      enable: 'Activer',
      deleting: 'Suppression...',
      deleteUser: 'Supprimer',
    },
    pagination: {
      ariaLabel: 'Pagination des utilisateurs',
      pageOf: (page, total) => `Page ${page} sur ${total}`,
      previous: 'Précédent',
      next: 'Suivant',
    },
    panel: {
      userProfile: 'Profil utilisateur',
      userDetails: 'Détails du compte',
      close: 'Fermer',
      noDisplayName: 'Aucun nom affiché',
      id: 'ID',
      displayName: 'Nom affiché',
      email: 'E-mail',
      roles: 'Rôles',
      status: 'Statut',
      twoFactorEnabled: '2FA activée',
      anonymous: 'Anonyme',
      yes: 'Oui',
      no: 'Non',
    },
    notifications: {
      accountEnabled: (label) => `Compte « ${label} » activé.`,
      accountDisabled: (label) => `Compte « ${label} » désactivé.`,
      userDeleted: (label) => `Utilisateur « ${label} » supprimé.`,
    },
    confirmDelete: {
      prompt: (label) => `Supprimer l’utilisateur « ${label} » de la base de données ? Cette action est irréversible.`,
      confirm: 'Supprimer',
      cancel: 'Annuler',
    },
    errors: {
      loadFailed: 'Échec du chargement des utilisateurs. Veuillez réessayer.',
      updateStatusFailed: 'Échec de la mise à jour du statut de l’utilisateur.',
      deleteFailed: 'Échec de la suppression de l’utilisateur.',
      unauthorized: 'Session expirée ou non connecté (401). Veuillez vous reconnecter.',
      forbidden: 'Action non autorisée (403) : le rôle administrateur ou un jeton CSRF valide est requis.',
    },
  },
  ar: {
    eyebrow: 'الإدارة',
    usersCount: (count) => {
      if (count === 1) return 'مستخدم واحد';
      if (count === 2) return 'مستخدمان';
      if (count >= 3 && count <= 10) return `${count} مستخدمين`;
      return `${count} مستخدم`;
    },
    subtitle: 'ابحث عن المستخدمين، وعاين الحسابات، وفعّل أو عطّل الوصول، واحذف المستخدمين.',
    refresh: 'تحديث',
    retry: 'إعادة المحاولة',
    searchLabel: 'البحث عن المستخدمين',
    searchPlaceholder: 'ابحث بالاسم أو البريد الإلكتروني...',
    searchButton: 'بحث',
    clearButton: 'مسح',
    loadingUsers: 'جارٍ تحميل المستخدمين...',
    emptySearch: (query) => `لا يوجد مستخدمون يطابقون "${query}".`,
    emptyDefault: 'لم يتم العثور على مستخدمين.',
    table: {
      user: 'المستخدم',
      email: 'البريد الإلكتروني',
      roles: 'الأدوار',
      status: 'الحالة',
      actions: 'الإجراءات',
    },
    youBadge: 'أنت',
    status: {
      active: 'نشط',
      disabled: 'معطّل',
    },
    actions: {
      viewUser: 'عرض المستخدم',
      viewProfile: 'عرض الملف',
      updating: 'جارٍ التحديث...',
      disable: 'تعطيل',
      enable: 'تفعيل',
      deleting: 'جارٍ الحذف...',
      deleteUser: 'حذف المستخدم',
    },
    pagination: {
      ariaLabel: 'ترقيم صفحات المستخدمين',
      pageOf: (page, total) => `صفحة ${page} من ${total}`,
      previous: 'السابق',
      next: 'التالي',
    },
    panel: {
      userProfile: 'ملف المستخدم',
      userDetails: 'تفاصيل الحساب',
      close: 'إغلاق',
      noDisplayName: 'بدون اسم عرض',
      id: 'المعرّف',
      displayName: 'اسم العرض',
      email: 'البريد الإلكتروني',
      roles: 'الأدوار',
      status: 'الحالة',
      twoFactorEnabled: 'المصادقة الثنائية',
      anonymous: 'مجهول',
      yes: 'نعم',
      no: 'لا',
    },
    notifications: {
      accountEnabled: (label) => `تم تفعيل الحساب "${label}".`,
      accountDisabled: (label) => `تم تعطيل الحساب "${label}".`,
      userDeleted: (label) => `تم حذف المستخدم "${label}".`,
    },
    confirmDelete: {
      prompt: (label) => `هل تريد حذف المستخدم "${label}" من قاعدة البيانات؟ لا يمكن التراجع عن هذا الإجراء.`,
      confirm: 'حذف المستخدم',
      cancel: 'إلغاء',
    },
    errors: {
      loadFailed: 'تعذّر تحميل المستخدمين. يرجى المحاولة مرة أخرى.',
      updateStatusFailed: 'تعذّر تحديث حالة المستخدم.',
      deleteFailed: 'تعذّر حذف المستخدم.',
      unauthorized: 'انتهت الجلسة أو لم يتم تسجيل الدخول (401). يرجى تسجيل الدخول مرة أخرى.',
      forbidden: 'غير مسموح (403): يلزم وجود صلاحية المشرف أو رمز CSRF صالح.',
    },
  },
};
