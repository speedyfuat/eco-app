// MongoDB initialization script for EcoChain
// This script runs when the MongoDB container starts for the first time

// Switch to the admin database to authenticate
db = db.getSiblingDB('admin');

// Authenticate as root user
db.auth('ecochain', 'ecochain123');

// Create emission_factors database
db = db.getSiblingDB('ecochain_emission_factors');

// Create application user for emission-factor-service
db.createUser({
    user: 'emission_service',
    pwd: 'emission123',
    roles: [
        { role: 'readWrite', db: 'ecochain_emission_factors' }
    ]
});

// Create initial collections
db.createCollection('emission_factors');
db.createCollection('emission_factor_updates');

// Create indexes for better performance
db.emission_factors.createIndex({ 'category': 1 });
db.emission_factors.createIndex({ 'subcategory': 1 });
db.emission_factors.createIndex({ 'scope': 1 });
db.emission_factors.createIndex({ 'region': 1 });

// Insert sample emission factors
db.emission_factors.insertMany([
    {
        categoryCode: 'ELECTRICITY',
        subcategory: 'Grid',
        scope: 'SCOPE_2',
        region: 'TR',
        unit: 'kgCO2e/kWh',
        value: 0.478,
        source: 'IPCC 2021',
        year: 2021,
        isActive: true,
        createdAt: new Date(),
        updatedAt: new Date()
    },
    {
        categoryCode: 'FUEL',
        subcategory: 'Diesel',
        scope: 'SCOPE_1',
        region: 'GLOBAL',
        unit: 'kgCO2e/L',
        value: 2.68,
        source: 'EPA 2023',
        year: 2023,
        isActive: true,
        createdAt: new Date(),
        updatedAt: new Date()
    },
    {
        categoryCode: 'FUEL',
        subcategory: 'Natural Gas',
        scope: 'SCOPE_1',
        region: 'GLOBAL',
        unit: 'kgCO2e/m3',
        value: 2.0,
        source: 'EPA 2023',
        year: 2023,
        isActive: true,
        createdAt: new Date(),
        updatedAt: new Date()
    },
    {
        categoryCode: 'TRANSPORT',
        subcategory: 'Road Freight',
        scope: 'SCOPE_3',
        region: 'EU',
        unit: 'kgCO2e/tkm',
        value: 0.062,
        source: 'DEFRA 2023',
        year: 2023,
        isActive: true,
        createdAt: new Date(),
        updatedAt: new Date()
    },
    {
        categoryCode: 'TRANSPORT',
        subcategory: 'Air Freight',
        scope: 'SCOPE_3',
        region: 'GLOBAL',
        unit: 'kgCO2e/tkm',
        value: 0.602,
        source: 'DEFRA 2023',
        year: 2023,
        isActive: true,
        createdAt: new Date(),
        updatedAt: new Date()
    }
]);

print('MongoDB initialization completed successfully!');
print('Created database: ecochain_emission_factors');
print('Created collections: emission_factors, emission_factor_updates');
print('Inserted sample emission factor data');
