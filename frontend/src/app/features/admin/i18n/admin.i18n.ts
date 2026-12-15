/**
 * Translations dictionary for the Admin page (`en`, `fr`, and `ar`).
 *
 * Instead of using Transloco JSON files for admin-specific copy, this file
 * stores typed strings and helper functions (like pluralization) in TypeScript
 * so missing keys are caught at compile time.
 */

import { LanguageCode } from '@/core/services/language.service';
import { ModerationFilter, ModerationType } from '../models/admin.model';

/** Identifiers for every error message the Admin page can display. */
export type AdminErrorKey =
  | 'loadFailed'
  | 'updateStatusFailed'
  | 'updateRolesFailed'
  | 'deleteFailed'
  | 'moderationLoadFailed'
  | 'moderationUpdateFailed'
  | 'selfLockout'
  | 'lastAdminRequired'
  | 'conflict'
  | 'unauthorized'
  | 'forbidden';

/** Shape of all translated labels, messages, and formatting functions for one language. */
export interface AdminTranslations {
  eyebrow: string;
  usersCount: (count: number) => string;
  moderationCount: (count: number) => string;
  subtitle: string;
  refresh: string;
  retry: string;
  tabs: {
    users: string;
    moderation: string;
  };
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
    grantAdmin: string;
    revokeAdmin: string;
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
    createdAt: string;
    yes: string;
    no: string;
  };
  moderation: {
    typeLabel: string;
    filterLabel: string;
    types: Record<ModerationType, string>;
    filters: Record<ModerationFilter, string>;
    loading: string;
    empty: string;
    untitled: string;
    table: {
      content: string;
      author: string;
      status: string;
      actions: string;
    };
    status: {
      visible: string;
      hidden: string;
    };
    actions: {
      hide: string;
      restore: string;
    };
  };
  notifications: {
    accountEnabled: (label: string) => string;
    accountDisabled: (label: string) => string;
    rolesUpdated: (label: string) => string;
    userDeleted: (label: string) => string;
    contentHidden: string;
    contentRestored: string;
  };
  confirmDelete: {
    prompt: (label: string) => string;
    confirm: string;
    cancel: string;
  };
  errors: Record<AdminErrorKey, string>;
}

/** Mapping from supported language code (`en`, `fr`, `ar`) to its Admin translations. */
export const ADMIN_TRANSLATIONS: Record<LanguageCode, AdminTranslations> = {
  en: {
    eyebrow: 'Administration',
    usersCount: (count) => (count === 1 ? '1 user' : `${count} users`),
    moderationCount: (count) => (count === 1 ? '1 item' : `${count} items`),
    subtitle: 'Manage users, roles, account access, and moderated content.',
    refresh: 'Refresh',
    retry: 'Retry',
    tabs: {
      users: 'Users',
      moderation: 'Moderation',
    },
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
      grantAdmin: 'Make admin',
      revokeAdmin: 'Remove admin',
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
      createdAt: 'Created At',
      yes: 'Yes',
      no: 'No',
    },
    moderation: {
      typeLabel: 'Content type',
      filterLabel: 'Visibility',
      types: {
        TRIP: 'Trips',
        CHAT_MESSAGE: 'Chat messages',
        DISCUSSION: 'Discussions',
        DISCUSSION_REPLY: 'Discussion replies',
      },
      filters: {
        all: 'All',
        visible: 'Visible',
        hidden: 'Hidden',
      },
      loading: 'Loading moderated content...',
      empty: 'No content found for this filter.',
      untitled: 'Untitled',
      table: {
        content: 'Content',
        author: 'Author',
        status: 'Status',
        actions: 'Actions',
      },
      status: {
        visible: 'Visible',
        hidden: 'Hidden',
      },
      actions: {
        hide: 'Hide',
        restore: 'Restore',
      },
    },
    notifications: {
      accountEnabled: (label) => `Enabled account "${label}".`,
      accountDisabled: (label) => `Disabled account "${label}".`,
      rolesUpdated: (label) => `Updated roles for "${label}".`,
      userDeleted: (label) => `Deleted user "${label}".`,
      contentHidden: 'Content hidden from public lists.',
      contentRestored: 'Content restored.',
    },
    confirmDelete: {
      prompt: (label) => `Delete user "${label}" from the database? This cannot be undone.`,
      confirm: 'Delete user',
      cancel: 'Cancel',
    },
    errors: {
      loadFailed: 'Failed to load users. Please try again.',
      updateStatusFailed: 'Failed to update user status.',
      updateRolesFailed: 'Failed to update user roles.',
      deleteFailed: 'Failed to delete user.',
      moderationLoadFailed: 'Failed to load moderation items.',
      moderationUpdateFailed: 'Failed to update content visibility.',
      selfLockout: 'You cannot disable, demote, or delete your own admin account.',
      lastAdminRequired: 'At least one enabled admin account must remain.',
      conflict: 'Action conflicts with current admin rules (409).',
      unauthorized: 'Session expired or not logged in (401). Please sign in again.',
      forbidden: 'Not allowed (403): admin role or valid CSRF token is required.',
    },
  },
  fr: {
    eyebrow: 'Administration',
    usersCount: (count) => (count <= 1 ? `${count} utilisateur` : `${count} utilisateurs`),
    moderationCount: (count) => (count <= 1 ? `${count} élément` : `${count} éléments`),
    subtitle: 'Gérez les utilisateurs, les rôles, l’accès aux comptes et la modération.',
    refresh: 'Actualiser',
    retry: 'Réessayer',
    tabs: {
      users: 'Utilisateurs',
      moderation: 'Modération',
    },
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
      grantAdmin: 'Nommer admin',
      revokeAdmin: 'Retirer admin',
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
      createdAt: 'Créé le',
      yes: 'Oui',
      no: 'Non',
    },
    moderation: {
      typeLabel: 'Type de contenu',
      filterLabel: 'Visibilité',
      types: {
        TRIP: 'Voyages',
        CHAT_MESSAGE: 'Messages',
        DISCUSSION: 'Discussions',
        DISCUSSION_REPLY: 'Réponses',
      },
      filters: {
        all: 'Tous',
        visible: 'Visibles',
        hidden: 'Masqués',
      },
      loading: 'Chargement du contenu...',
      empty: 'Aucun contenu trouvé pour ce filtre.',
      untitled: 'Sans titre',
      table: {
        content: 'Contenu',
        author: 'Auteur',
        status: 'Statut',
        actions: 'Actions',
      },
      status: {
        visible: 'Visible',
        hidden: 'Masqué',
      },
      actions: {
        hide: 'Masquer',
        restore: 'Restaurer',
      },
    },
    notifications: {
      accountEnabled: (label) => `Compte « ${label} » activé.`,
      accountDisabled: (label) => `Compte « ${label} » désactivé.`,
      rolesUpdated: (label) => `Rôles mis à jour pour « ${label} ».`,
      userDeleted: (label) => `Utilisateur « ${label} » supprimé.`,
      contentHidden: 'Contenu masqué des listes publiques.',
      contentRestored: 'Contenu restauré.',
    },
    confirmDelete: {
      prompt: (label) => `Supprimer l’utilisateur « ${label} » de la base de données ? Cette action est irréversible.`,
      confirm: 'Supprimer',
      cancel: 'Annuler',
    },
    errors: {
      loadFailed: 'Échec du chargement des utilisateurs. Veuillez réessayer.',
      updateStatusFailed: 'Échec de la mise à jour du statut de l’utilisateur.',
      updateRolesFailed: 'Échec de la mise à jour des rôles.',
      deleteFailed: 'Échec de la suppression de l’utilisateur.',
      moderationLoadFailed: 'Échec du chargement des éléments à modérer.',
      moderationUpdateFailed: 'Échec de la mise à jour de la visibilité.',
      selfLockout: 'Vous ne pouvez pas désactiver, rétrograder ou supprimer votre propre compte.',
      lastAdminRequired: 'Au moins un compte administrateur actif doit rester.',
      conflict: 'Action en conflit avec les règles d’administration (409).',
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
    moderationCount: (count) => {
      if (count === 1) return 'عنصر واحد';
      if (count === 2) return 'عنصران';
      if (count >= 3 && count <= 10) return `${count} عناصر`;
      return `${count} عنصر`;
    },
    subtitle: 'إدارة المستخدمين والأدوار والوصول والمحتوى الخاضع للإشراف.',
    refresh: 'تحديث',
    retry: 'إعادة المحاولة',
    tabs: {
      users: 'المستخدمون',
      moderation: 'الإشراف',
    },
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
      grantAdmin: 'منح الإشراف',
      revokeAdmin: 'إزالة الإشراف',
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
      createdAt: 'تاريخ الإنشاء',
      yes: 'نعم',
      no: 'لا',
    },
    moderation: {
      typeLabel: 'نوع المحتوى',
      filterLabel: 'الظهور',
      types: {
        TRIP: 'الرحلات',
        CHAT_MESSAGE: 'رسائل الدردشة',
        DISCUSSION: 'المناقشات',
        DISCUSSION_REPLY: 'الردود',
      },
      filters: {
        all: 'الكل',
        visible: 'ظاهر',
        hidden: 'مخفي',
      },
      loading: 'جارٍ تحميل المحتوى...',
      empty: 'لا يوجد محتوى لهذا المرشح.',
      untitled: 'بدون عنوان',
      table: {
        content: 'المحتوى',
        author: 'الكاتب',
        status: 'الحالة',
        actions: 'الإجراءات',
      },
      status: {
        visible: 'ظاهر',
        hidden: 'مخفي',
      },
      actions: {
        hide: 'إخفاء',
        restore: 'استعادة',
      },
    },
    notifications: {
      accountEnabled: (label) => `تم تفعيل الحساب "${label}".`,
      accountDisabled: (label) => `تم تعطيل الحساب "${label}".`,
      rolesUpdated: (label) => `تم تحديث أدوار "${label}".`,
      userDeleted: (label) => `تم حذف المستخدم "${label}".`,
      contentHidden: 'تم إخفاء المحتوى من القوائم العامة.',
      contentRestored: 'تمت استعادة المحتوى.',
    },
    confirmDelete: {
      prompt: (label) => `هل تريد حذف المستخدم "${label}" من قاعدة البيانات؟ لا يمكن التراجع عن هذا الإجراء.`,
      confirm: 'حذف المستخدم',
      cancel: 'إلغاء',
    },
    errors: {
      loadFailed: 'تعذّر تحميل المستخدمين. يرجى المحاولة مرة أخرى.',
      updateStatusFailed: 'تعذّر تحديث حالة المستخدم.',
      updateRolesFailed: 'تعذّر تحديث الأدوار.',
      deleteFailed: 'تعذّر حذف المستخدم.',
      moderationLoadFailed: 'تعذّر تحميل عناصر الإشراف.',
      moderationUpdateFailed: 'تعذّر تحديث ظهور المحتوى.',
      selfLockout: 'لا يمكنك تعطيل حسابك أو خفض صلاحياته أو حذفه.',
      lastAdminRequired: 'يجب أن يبقى حساب مشرف واحد مفعّل على الأقل.',
      conflict: 'يتعارض الإجراء مع قواعد الإدارة الحالية (409).',
      unauthorized: 'انتهت الجلسة أو لم يتم تسجيل الدخول (401). يرجى تسجيل الدخول مرة أخرى.',
      forbidden: 'غير مسموح (403): يلزم وجود صلاحية المشرف أو رمز CSRF صالح.',
    },
  },
};
