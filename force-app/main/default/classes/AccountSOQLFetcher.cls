/**
 * Fetches Account records using SOQL.
 * Provides common query helpers for listing, lookup by Id, and search by name.
 */
public with sharing class AccountSOQLFetcher {

    /**
     * Returns Account records with standard fields.
     * @param recordLimit Maximum number of records to return (capped at 50,000).
     */
    public static List<Account> getAccounts(Integer recordLimit) {
        Integer safeLimit = normalizeLimit(recordLimit);
        return [
            SELECT Id, Name, Industry, Phone, Website, Type, BillingCity, BillingCountry
            FROM Account
            ORDER BY Name
            LIMIT :safeLimit
        ];
    }

    /**
     * Returns a single Account by Id, or null if not found.
     */
    public static Account getAccountById(Id accountId) {
        if (accountId == null) {
            return null;
        }
        List<Account> accounts = [
            SELECT Id, Name, Industry, Phone, Website, Type,
                   BillingStreet, BillingCity, BillingState, BillingPostalCode, BillingCountry
            FROM Account
            WHERE Id = :accountId
            LIMIT 1
        ];
        return accounts.isEmpty() ? null : accounts[0];
    }

    /**
     * Returns Accounts whose Name matches the given search term (case-insensitive contains).
     */
    public static List<Account> searchAccountsByName(String searchTerm, Integer recordLimit) {
        if (String.isBlank(searchTerm)) {
            return new List<Account>();
        }
        Integer safeLimit = normalizeLimit(recordLimit);
        // Bind variable prevents SOQL injection; no manual escaping needed.
        String likePattern = '%' + searchTerm.trim() + '%';
        return [
            SELECT Id, Name, Industry, Phone, Website, Type
            FROM Account
            WHERE Name LIKE :likePattern
            ORDER BY Name
            LIMIT :safeLimit
        ];
    }

    /**
     * Returns Accounts filtered by Industry.
     */
    public static List<Account> getAccountsByIndustry(String industry, Integer recordLimit) {
        if (String.isBlank(industry)) {
            return new List<Account>();
        }
        Integer safeLimit = normalizeLimit(recordLimit);
        return [
            SELECT Id, Name, Industry, Phone, Website, Type
            FROM Account
            WHERE Industry = :industry
            ORDER BY Name
            LIMIT :safeLimit
        ];
    }

    private static Integer normalizeLimit(Integer recordLimit) {
        if (recordLimit == null || recordLimit < 1) {
            return 100;
        }
        return Math.min(recordLimit, 50000);
    }
}
