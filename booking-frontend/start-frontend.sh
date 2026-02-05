#!/bin/bash

echo "🎬 Starting BookMyShow Frontend..."
echo ""

# Check if node_modules exists
if [ ! -d "node_modules" ]; then
    echo "📦 Installing dependencies..."
    npm install
    echo ""
fi

echo "🚀 Starting development server..."
echo "Frontend will be available at: http://localhost:4200"
echo ""

npm start
