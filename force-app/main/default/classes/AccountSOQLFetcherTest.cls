@IsTest
private class AccountSOQLFetcherTest {

    @TestSetup
    static void setupData() {
        List<Account> accounts = new List<Account>{
            new Account(Name = 'Acme Corp', Industry = 'Technology', Phone = '111-111-1111'),
            new Account(Name = 'Global Industries', Industry = 'Manufacturing', Phone = '222-222-2222'),
            new Account(Name = 'Acme Retail', Industry = 'Retail', Phone = '333-333-3333')
        };
        insert accounts;
    }

    @IsTest
    static void testGetAccounts() {
        Test.startTest();
        List<Account> results = AccountSOQLFetcher.getAccounts(10);
        Test.stopTest();

        System.assert(!results.isEmpty(), 'Expected Account records');
        System.assert(results.size() <= 10, 'Should respect limit');
    }

    @IsTest
    static void testGetAccountById() {
        Account existing = [SELECT Id FROM Account WHERE Name = 'Acme Corp' LIMIT 1];

        Test.startTest();
        Account result = AccountSOQLFetcher.getAccountById(existing.Id);
        Account missing = AccountSOQLFetcher.getAccountById(null);
        Test.stopTest();

        System.assertNotEquals(null, result, 'Account should be found');
        System.assertEquals('Acme Corp', result.Name);
        System.assertEquals(null, missing, 'Null Id should return null');
    }

    @IsTest
    static void testSearchAccountsByName() {
        Test.startTest();
        List<Account> results = AccountSOQLFetcher.searchAccountsByName('Acme', 10);
        List<Account> empty = AccountSOQLFetcher.searchAccountsByName('', 10);
        Test.stopTest();

        System.assertEquals(2, results.size(), 'Expected two Acme accounts');
        System.assertEquals(0, empty.size(), 'Blank search should return empty list');
    }

    @IsTest
    static void testGetAccountsByIndustry() {
        Test.startTest();
        List<Account> results = AccountSOQLFetcher.getAccountsByIndustry('Technology', 10);
        Test.stopTest();

        System.assertEquals(1, results.size());
        System.assertEquals('Technology', results[0].Industry);
    }
}
